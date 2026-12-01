package com.momoassistant.ingestion.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.momoassistant.ai.GeminiClient.AiUnavailableException;
import com.momoassistant.ai.ReceiptExtractor.CategoryOption;
import com.momoassistant.ai.TransactionCategorizer;
import com.momoassistant.category.domain.Category;
import com.momoassistant.category.service.CategoryService;
import com.momoassistant.common.web.BusinessException;
import com.momoassistant.ingestion.csv.ColumnGuesser;
import com.momoassistant.ingestion.csv.CsvReader;
import com.momoassistant.ingestion.csv.CsvValues;
import com.momoassistant.ingestion.dto.CsvDtos.AmountSign;
import com.momoassistant.ingestion.dto.CsvDtos.ColumnMapping;
import com.momoassistant.ingestion.dto.CsvDtos.ConfirmRequest;
import com.momoassistant.ingestion.dto.CsvDtos.CsvPreview;
import com.momoassistant.ingestion.dto.CsvDtos.ImportResult;
import com.momoassistant.ingestion.dto.CsvDtos.ImportRow;
import com.momoassistant.ingestion.dto.CsvDtos.NormalizeRequest;
import com.momoassistant.ingestion.dto.CsvDtos.NormalizeResult;
import com.momoassistant.ingestion.dto.CsvDtos.NormalizedRow;
import com.momoassistant.ingestion.dto.CsvDtos.ReceiptMatch;
import com.momoassistant.ingestion.domain.PaymentMatching;
import com.momoassistant.ingestion.domain.Receipt;
import com.momoassistant.ingestion.repository.ReceiptRepository;
import com.momoassistant.inventory.domain.NameNormalizer;
import com.momoassistant.transaction.domain.TransactionSource;
import com.momoassistant.transaction.domain.TransactionType;
import com.momoassistant.transaction.repository.TransactionRepository;
import com.momoassistant.transaction.service.TransactionService;

import lombok.RequiredArgsConstructor;

/** CSV statement import: preview → map columns + categorize → confirm. */
@Service
@RequiredArgsConstructor
public class CsvImportService {

    private static final Logger log = LoggerFactory.getLogger(CsvImportService.class);
    static final int MAX_BYTES = 2 * 1024 * 1024;
    static final int MAX_ROWS = 2000;

    private final CategoryService categories;
    private final TransactionCategorizer categorizer;
    private final TransactionRepository transactionRepo;
    private final TransactionService transactions;
    private final ReceiptRepository receipts;

    public CsvPreview preview(MultipartFile file) {
        if (file.isEmpty() || file.getSize() > MAX_BYTES) {
            throw new BusinessException("INVALID_CSV", "File CSV trống hoặc lớn hơn 2MB");
        }
        String text;
        try {
            text = CsvReader.decode(file.getBytes());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        char delimiter = CsvReader.detectDelimiter(text);
        List<List<String>> rows = CsvReader.parse(text, delimiter);
        if (rows.isEmpty()) {
            throw new BusinessException("INVALID_CSV", "Không đọc được dòng nào trong file");
        }
        if (rows.size() > MAX_ROWS) {
            rows = rows.subList(0, MAX_ROWS);
        }
        var g = ColumnGuesser.guess(rows);
        AmountSign sign = g.amountColumn() != null ? AmountSign.NEGATIVE_IS_EXPENSE : null;
        return new CsvPreview(delimiter, g.headerRow(), rows, new ColumnMapping(g.dateColumn(), g.descriptionColumn(),
                g.amountColumn(), g.debitColumn(), g.creditColumn(), sign));
    }

    public NormalizeResult normalize(long userId, NormalizeRequest req) {
        ColumnMapping m = req.mapping();
        boolean split = m.debitColumn() != null || m.creditColumn() != null;
        if (!split && m.amountColumn() == null) {
            throw new BusinessException("INVALID_MAPPING", "Chọn cột số tiền, hoặc cột ghi nợ / ghi có");
        }

        List<NormalizedRow> rows = new ArrayList<>();
        for (int i = 0; i < req.rows().size(); i++) {
            List<String> r = req.rows().get(i);
            LocalDate date = CsvValues.parseDate(cell(r, m.dateColumn()));
            String desc = truncate(cell(r, m.descriptionColumn()));
            TransactionType type = null;
            Long amount = null;
            if (split) {
                Long out = abs(CsvValues.parseAmount(cell(r, m.debitColumn())));
                Long in = abs(CsvValues.parseAmount(cell(r, m.creditColumn())));
                if (out != null && out > 0) {
                    type = TransactionType.EXPENSE;
                    amount = out;
                } else if (in != null && in > 0) {
                    type = TransactionType.INCOME;
                    amount = in;
                }
            } else {
                Long v = CsvValues.parseAmount(cell(r, m.amountColumn()));
                if (v != null && v != 0) {
                    boolean expense = m.amountSign() == AmountSign.ALL_EXPENSE || v < 0;
                    type = expense ? TransactionType.EXPENSE : TransactionType.INCOME;
                    amount = Math.abs(v);
                }
            }
            String error = date == null ? "Không đọc được ngày" : amount == null ? "Không có số tiền" : null;
            String category = type == TransactionType.INCOME ? "INCOME" : null;
            boolean duplicate = error == null
                    && transactionRepo.existsByUserIdAndOccurredOnAndTypeAndAmountAndDescription(userId, date, type, amount, desc);
            rows.add(new NormalizedRow(i, date, type, amount, desc, category, duplicate, error, null));
        }
        NormalizeResult categorized = categorize(rows);
        return new NormalizeResult(attachReceiptMatches(userId, categorized.rows()), categorized.aiCategorized());
    }

    /**
     * Marks statement rows whose payment was already saved from a scanned receipt (same total, within a few
     * days). The UI leaves them unticked; the user can still import one that is really a separate payment.
     */
    private List<NormalizedRow> attachReceiptMatches(long userId, List<NormalizedRow> rows) {
        List<PaymentMatching.Payment> statement = rows.stream()
                .filter(r -> r.error() == null && !r.duplicate() && r.type() == TransactionType.EXPENSE)
                .map(r -> new PaymentMatching.Payment(r.index(), r.occurredOn(), r.amount()))
                .toList();
        if (statement.isEmpty()) {
            return rows;
        }
        LocalDate from = statement.stream().map(PaymentMatching.Payment::date).min(LocalDate::compareTo).orElseThrow();
        LocalDate to = statement.stream().map(PaymentMatching.Payment::date).max(LocalDate::compareTo).orElseThrow();
        List<PaymentMatching.Payment> receiptPayments = transactionRepo.receiptTotals(userId,
                from.minusDays(PaymentMatching.WINDOW_DAYS), to.plusDays(PaymentMatching.WINDOW_DAYS)).stream()
                .map(o -> new PaymentMatching.Payment((Long) o[0], (LocalDate) o[2], ((Number) o[1]).longValue()))
                .toList();
        if (receiptPayments.isEmpty()) {
            return rows;
        }
        Map<Long, Long> pairs = PaymentMatching.pair(statement, receiptPayments);
        Map<Long, PaymentMatching.Payment> paymentById = new java.util.HashMap<>();
        receiptPayments.forEach(p -> paymentById.put(p.id(), p));
        Map<Long, Receipt> receiptById = new java.util.HashMap<>();
        receipts.findAllById(pairs.values()).forEach(r -> receiptById.put(r.getId(), r));

        return rows.stream().map(r -> {
            Long receiptId = pairs.get((long) r.index());
            if (receiptId == null) {
                return r;
            }
            Receipt receipt = receiptById.get(receiptId);
            PaymentMatching.Payment p = paymentById.get(receiptId);
            return r.withReceiptMatch(new ReceiptMatch(receiptId, receipt == null ? null : receipt.getMerchant(),
                    p.date(), p.amount()));
        }).toList();
    }

    @Transactional
    public ImportResult confirm(long userId, ConfirmRequest req) {
        Map<String, Category> byCode = new java.util.HashMap<>();
        categories.list().forEach(c -> byCode.put(c.getCode(), c));
        int imported = 0;
        int skipped = 0;
        long income = 0;
        long expense = 0;
        Set<String> seen = new HashSet<>();
        for (ImportRow r : req.rows()) {
            String desc = truncate(r.description());
            String key = r.occurredOn() + "|" + r.type() + "|" + r.amount() + "|" + desc;
            if (!seen.add(key) || transactionRepo.existsByUserIdAndOccurredOnAndTypeAndAmountAndDescription(
                    userId, r.occurredOn(), r.type(), r.amount(), desc)) {
                skipped++;
                continue;
            }
            Category cat = r.type() == TransactionType.INCOME ? byCode.get("INCOME")
                    : byCode.getOrDefault(r.categoryCode(), byCode.get("OTHER"));
            if (cat == null || ("INCOME".equals(cat.getCode()) && r.type() == TransactionType.EXPENSE)) {
                cat = byCode.get("OTHER");
            }
            transactions.record(userId, r.type(), r.amount(), r.occurredOn(), cat, desc, TransactionSource.CSV, null);
            imported++;
            if (r.type() == TransactionType.INCOME) {
                income += r.amount();
            } else {
                expense += r.amount();
            }
        }
        return new ImportResult(imported, skipped, income, expense);
    }

    private NormalizeResult categorize(List<NormalizedRow> rows) {
        List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).error() == null && rows.get(i).type() == TransactionType.EXPENSE) {
                idx.add(i);
            }
        }
        List<CategoryOption> options = categories.list().stream().filter(c -> !"INCOME".equals(c.getCode()))
                .map(c -> new CategoryOption(c.getCode(), c.getName(), c.isConsumable())).toList();
        String[] codes = new String[rows.size()];
        boolean ai = !idx.isEmpty();
        try {
            for (int from = 0; from < idx.size(); from += TransactionCategorizer.MAX_BATCH) {
                List<Integer> batch = idx.subList(from, Math.min(idx.size(), from + TransactionCategorizer.MAX_BATCH));
                List<String> result = categorizer.categorize(batch.stream().map(i -> rows.get(i).description()).toList(), options);
                for (int k = 0; k < batch.size(); k++) {
                    codes[batch.get(k)] = result.get(k);
                }
            }
        } catch (AiUnavailableException e) {
            log.warn("CSV categorization fell back to keywords: {}", e.getMessage());
            ai = false;
        }
        List<NormalizedRow> out = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            NormalizedRow r = rows.get(i);
            String code = r.categoryCode();
            if (code == null && r.type() == TransactionType.EXPENSE) {
                code = codes[i] != null ? codes[i] : keywordCategory(r.description());
            }
            out.add(r.withCategory(code));
        }
        return new NormalizeResult(out, ai);
    }

    private static final Map<String, List<String>> KEYWORDS = Map.of(
            "TRANSPORT", List.of("grab", "be group", "xanh sm", "gojek", "xang", "petrolimex", "gui xe"),
            "BILLS", List.of("dien", "nuoc", "internet", "fpt", "viettel", "vnpt", "cuoc"),
            "SHOPPING", List.of("shopee", "lazada", "tiki", "tiktok"),
            "BEVERAGE", List.of("cafe", "coffee", "highlands", "phuc long", "starbucks", "tra sua"),
            "GROCERY", List.of("coopmart", "winmart", "bach hoa xanh", "lotte mart", "aeon", "go mart"),
            "FOOD", List.of("shopeefood", "grabfood", "baemin", "com", "bun", "pho"),
            "ENTERTAINMENT", List.of("cgv", "netflix", "spotify", "steam", "galaxy cinema"),
            "HEALTH", List.of("pharmacity", "long chau", "benh vien", "gym", "nha thuoc"));

    /** Offline fallback when the AI is unavailable. */
    static String keywordCategory(String description) {
        String n = " " + NameNormalizer.normalize(description) + " ";
        // food delivery before generic shopping
        for (String code : List.of("FOOD", "TRANSPORT", "BILLS", "BEVERAGE", "GROCERY", "SHOPPING", "ENTERTAINMENT", "HEALTH")) {
            for (String k : KEYWORDS.get(code)) {
                if (n.contains(" " + k + " ") || (k.length() > 4 && n.contains(k))) {
                    return code;
                }
            }
        }
        return "OTHER";
    }

    private static String cell(List<String> row, Integer col) {
        return col == null || col < 0 || col >= row.size() ? null : row.get(col);
    }

    private static Long abs(Long v) {
        return v == null ? null : Math.abs(v);
    }

    private static String truncate(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        String t = s.trim();
        return t.length() > 300 ? t.substring(0, 300) : t;
    }
}
