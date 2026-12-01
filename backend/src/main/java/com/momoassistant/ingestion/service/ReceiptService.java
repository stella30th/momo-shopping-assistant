package com.momoassistant.ingestion.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.momoassistant.ai.GeminiClient;
import com.momoassistant.ai.GeminiClient.AiUnavailableException;
import com.momoassistant.ai.ReceiptExtractor;
import com.momoassistant.ai.ReceiptExtractor.CategoryOption;
import com.momoassistant.ai.ReceiptExtractor.ExtractedLine;
import com.momoassistant.ai.ReceiptExtractor.ExtractedReceipt;
import com.momoassistant.category.domain.Category;
import com.momoassistant.category.service.CategoryService;
import com.momoassistant.common.time.AppClock;
import com.momoassistant.common.web.BusinessException;
import com.momoassistant.common.web.NotFoundException;
import com.momoassistant.ingestion.domain.OverlapDeduplicator;
import com.momoassistant.ingestion.domain.PaymentMatching;
import com.momoassistant.ingestion.domain.Receipt;
import com.momoassistant.ingestion.domain.ReceiptPriceAdjuster;
import com.momoassistant.ingestion.dto.PurchaseDtos.PurchaseRequest;
import com.momoassistant.ingestion.dto.PurchaseDtos.PurchaseResult;
import com.momoassistant.ingestion.dto.ReceiptDtos.BankMatch;
import com.momoassistant.ingestion.dto.ReceiptDtos.DraftLine;
import com.momoassistant.ingestion.dto.ReceiptDtos.DuplicateReceipt;
import com.momoassistant.ingestion.dto.ReceiptDtos.PriceAdjustment;
import com.momoassistant.ingestion.dto.ReceiptDtos.ReceiptDraft;
import com.momoassistant.ingestion.dto.ReceiptDtos.Warning;
import com.momoassistant.ingestion.repository.ReceiptRepository;
import com.momoassistant.inventory.domain.LifecycleEstimator;
import com.momoassistant.inventory.domain.NameNormalizer;
import com.momoassistant.inventory.domain.Product;
import com.momoassistant.inventory.repository.ProductRepository;
import com.momoassistant.transaction.domain.Transaction;
import com.momoassistant.transaction.domain.TransactionSource;
import com.momoassistant.transaction.repository.TransactionRepository;

import lombok.RequiredArgsConstructor;

/**
 * Receipt flow: upload → AI draft (nothing saved as spending yet) → user reviews → confirm.
 * The AI call runs outside any DB transaction.
 */
@Service
@RequiredArgsConstructor
public class ReceiptService {

    private static final Logger log = LoggerFactory.getLogger(ReceiptService.class);
    private static final String FALLBACK_CATEGORY = "OTHER";
    /** Photos of one long receipt; also keeps the Gemini request under its inline size limit. */
    public static final int MAX_PHOTOS = 4;

    private final UploadStorage storage;
    private final ReceiptRepository receipts;
    private final ReceiptExtractor extractor;
    private final CategoryService categories;
    private final ProductRepository products;
    private final PurchaseService purchases;
    private final TransactionRepository transactions;
    private final AppClock clock;

    /** @param files one photo, or up to {@link #MAX_PHOTOS} consecutive photos of one long receipt, top first */
    public ReceiptDraft upload(long userId, List<MultipartFile> files) {
        if (files == null || files.isEmpty() || files.size() > MAX_PHOTOS) {
            throw new BusinessException("INVALID_PHOTOS", "Chọn từ 1 đến " + MAX_PHOTOS + " ảnh cho một hóa đơn");
        }
        List<UploadStorage.Stored> photos = files.stream().map(f -> storage.saveImage(userId, f)).toList();
        Receipt receipt = receipts.save(new Receipt(userId,
                String.join(";", photos.stream().map(UploadStorage.Stored::relativePath).toList())));

        List<Category> cats = categories.list().stream().filter(c -> !"INCOME".equals(c.getCode())).toList();
        List<Product> owned = products.findByUserIdOrderByNameAsc(userId);
        var today = clock.today(userId);

        ExtractedReceipt extracted;
        try {
            extracted = extractor.extract(
                    photos.stream().map(p -> new GeminiClient.Image(p.mimeType(), p.bytes())).toList(),
                    cats.stream().map(c -> new CategoryOption(c.getCode(), c.getName(), c.isConsumable())).toList(),
                    owned.stream().map(Product::getName).toList(), today);
        } catch (AiUnavailableException e) {
            log.warn("Receipt {} not parsed: {}", receipt.getId(), e.getMessage());
            receipt.setStatus(Receipt.Status.FAILED);
            receipts.save(receipt);
            return new ReceiptDraft(receipt.getId(), null, today, null, 0, List.of(),
                    List.of(Warning.AI_FAILED), null, null, null);
        }

        extracted = extracted.withTotal(ReceiptPriceAdjuster.paidTotal(
                extracted.items().stream()
                        .filter(l -> l.name() != null && l.unitPrice() != null && l.unitPrice() >= 0)
                        .map(l -> new ReceiptPriceAdjuster.Line(l.quantity() == null || l.quantity() < 1 ? 1 : l.quantity(),
                                l.unitPrice()))
                        .toList(),
                extracted.total(), extracted.taxAmount()));
        receipt.setStatus(Receipt.Status.PARSED);
        receipt.setMerchant(extracted.merchant());
        receipt.setPurchasedOn(extracted.purchasedOn());
        receipt.setTotalAmount(extracted.total());
        receipt.setAiRawJson(extracted.rawJson());
        receipts.save(receipt);

        ReceiptDraft draft = buildDraft(receipt.getId(), extracted, cats, owned, today);
        long paid = draft.total() != null ? draft.total() : draft.linesTotal();
        if (paid <= 0) {
            return draft;
        }
        return draft.with(findBankMatch(userId, draft.purchasedOn(), paid),
                findDuplicate(userId, receipt.getId(), draft.purchasedOn(), draft.total()));
    }

    /** A CSV statement row that is probably this same payment (imported before the receipt was scanned). */
    private BankMatch findBankMatch(long userId, LocalDate date, long paid) {
        var rows = transactions.findPaymentCandidates(userId, TransactionSource.CSV,
                paid - PaymentMatching.AMOUNT_TOLERANCE, paid + PaymentMatching.AMOUNT_TOLERANCE,
                date.minusDays(PaymentMatching.WINDOW_DAYS), date.plusDays(PaymentMatching.WINDOW_DAYS));
        Map<Long, Transaction> byId = rows.stream().collect(Collectors.toMap(Transaction::getId, t -> t));
        return PaymentMatching.best(date, paid,
                rows.stream().map(t -> new PaymentMatching.Payment(t.getId(), t.getOccurredOn(), t.getAmount())).toList())
                .map(p -> byId.get(p.id()))
                .map(t -> new BankMatch(t.getId(), t.getOccurredOn(), t.getAmount(), t.getDescription()))
                .orElse(null);
    }

    private DuplicateReceipt findDuplicate(long userId, long receiptId, LocalDate date, Long total) {
        if (total == null) {
            return null;
        }
        return receipts.findByUserIdAndStatusAndPurchasedOnAndTotalAmount(userId, Receipt.Status.CONFIRMED, date, total)
                .stream()
                .filter(r -> r.getId() != receiptId)
                .findFirst()
                .map(r -> new DuplicateReceipt(r.getId(), r.getPurchasedOn(), r.getMerchant()))
                .orElse(null);
    }

    /**
     * A purchase cannot be in the future. Screenshots like "Đã giao vào 29 tháng 8" carry no year, so a date
     * after today is most likely last year's; anything further off falls back to today.
     */
    static LocalDate purchaseDate(LocalDate read, LocalDate today) {
        if (read == null) {
            return today;
        }
        if (!read.isAfter(today)) {
            return read;
        }
        LocalDate lastYear = read.minusYears(1);
        return lastYear.isAfter(today) ? today : lastYear;
    }

    /** Turns AI output into a safe draft: valid categories, clamped cycles, matched cupboard products. */
    static ReceiptDraft buildDraft(long receiptId, ExtractedReceipt ex, List<Category> cats, List<Product> owned,
            LocalDate today) {
        Map<String, Category> byCode = cats.stream().collect(Collectors.toMap(Category::getCode, c -> c));
        Map<String, Product> byNormalized = new HashMap<>();
        owned.forEach(p -> byNormalized.put(p.getNormalizedName(), p));

        List<DraftLine> lines = new ArrayList<>();
        for (ExtractedLine l : ex.items()) {
            if (l.name() == null || l.unitPrice() == null || l.unitPrice() < 0) {
                continue;
            }
            Product match = null;
            if (l.existingProduct() != null) {
                match = byNormalized.get(NameNormalizer.normalize(l.existingProduct()));
            }
            if (match == null) {
                match = byNormalized.get(NameNormalizer.normalize(l.name()));
            }
            Category cat = match != null ? match.getCategory()
                    : byCode.getOrDefault(l.categoryCode(), byCode.get(FALLBACK_CATEGORY));
            String unit = l.sizeUnit() != null && ReceiptExtractor.SIZE_UNITS.contains(l.sizeUnit()) ? l.sizeUnit() : null;
            var size = unit != null && l.sizeValue() != null && l.sizeValue().signum() > 0 ? l.sizeValue() : null;

            Integer cycle = null;
            if (cat.isConsumable()) {
                int estimate = LifecycleEstimator.estimate(cat.getDefaultDaysPerUnit(), cat.getReferenceSize(),
                        cat.getSizeUnit(), size, size == null ? null : unit);
                cycle = match != null ? match.getCycleDays() : LifecycleEstimator.clampSuggestion(l.suggestedCycleDays(), estimate);
            }
            lines.add(new DraftLine(
                    l.name(),
                    match != null ? match.getName() : l.name(),
                    cat.getCode(),
                    l.quantity() == null || l.quantity() < 1 ? 1 : l.quantity(),
                    l.unitPrice(),
                    size,
                    size == null ? null : unit,
                    cat.isConsumable() ? l.expiryDate() : null,
                    cycle,
                    match != null ? match.getId() : null,
                    match != null ? match.getName() : null,
                    match != null ? match.getCycleDays() : null,
                    null));
        }

        // Overlapping photos of one long receipt: drop lines listed twice when the printed total proves it.
        List<Integer> repeated = OverlapDeduplicator.duplicatesToDrop(lines.stream()
                .map(d -> new OverlapDeduplicator.Line(NameNormalizer.normalize(d.rawName()), d.quantity(), d.unitPrice()))
                .toList(), ex.total());
        if (!repeated.isEmpty()) {
            List<DraftLine> kept = new ArrayList<>();
            for (int i = 0; i < lines.size(); i++) {
                if (!repeated.contains(i)) {
                    kept.add(lines.get(i));
                }
            }
            lines = kept;
        }

        // Tax / shipping / vouchers: make lines add up to what was actually paid.
        PriceAdjustment adjustment = null;
        List<ReceiptPriceAdjuster.Line> rawLines = lines.stream()
                .map(d -> new ReceiptPriceAdjuster.Line(d.quantity(), d.unitPrice())).toList();
        boolean explained = ReceiptPriceAdjuster.breakdownExplains(rawLines, ex.total(), ex.taxAmount(),
                ex.shippingFee(), ex.discounts());
        var adjusted = ReceiptPriceAdjuster.adjust(rawLines, ex.total(), explained);
        if (adjusted != null) {
            List<DraftLine> scaled = new ArrayList<>();
            for (int i = 0; i < lines.size(); i++) {
                DraftLine d = lines.get(i);
                scaled.add(new DraftLine(d.rawName(), d.name(), d.categoryCode(), d.quantity(), adjusted.unitPrices()[i],
                        d.sizeValue(), d.sizeUnit(), d.expiryDate(), d.suggestedCycleDays(), d.matchedProductId(),
                        d.matchedProductName(), d.matchedCycleDays(), d.unitPrice()));
            }
            lines = scaled;
            adjustment = new PriceAdjustment(adjusted.linesTotalBefore(), adjusted.difference(), adjusted.vatPercent());
        }

        long linesTotal = lines.stream().mapToLong(d -> d.unitPrice() * d.quantity()).sum();
        List<Warning> warnings = new ArrayList<>();
        if (lines.isEmpty()) {
            warnings.add(Warning.NO_ITEMS);
        }
        if (!repeated.isEmpty()) {
            warnings.add(Warning.OVERLAP_REMOVED);
        }
        if (ex.total() != null && Math.abs(ex.total() - linesTotal) > Math.max(1_000, ex.total() / 100)) {
            warnings.add(Warning.TOTAL_MISMATCH);
        }
        LocalDate date = purchaseDate(ex.purchasedOn(), today);
        if (ex.purchasedOn() == null || date.equals(today) && !ex.purchasedOn().equals(today)) {
            warnings.add(Warning.DATE_MISSING);
        } else if (!date.equals(ex.purchasedOn())) {
            warnings.add(Warning.DATE_YEAR_GUESSED);
        }
        return new ReceiptDraft(receiptId, ex.merchant(), date, ex.total(), linesTotal, lines, warnings, adjustment,
                null, null);
    }

    /**
     * @param replaceTransactionId CSV statement row for this same payment; it is removed so the payment is
     *                             counted once (as the itemised receipt lines)
     */
    @Transactional
    public PurchaseResult confirm(long userId, long receiptId, PurchaseRequest req, Long replaceTransactionId) {
        Receipt receipt = receipts.findByIdAndUserId(receiptId, userId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy hóa đơn"));
        if (receipt.getStatus() == Receipt.Status.CONFIRMED) {
            throw new BusinessException("RECEIPT_CONFIRMED", "Hóa đơn này đã được lưu", HttpStatus.CONFLICT);
        }
        PurchaseResult result = purchases.save(userId, req, TransactionSource.RECEIPT, receipt.getId());
        if (replaceTransactionId != null) {
            Transaction row = transactions.findByIdAndUserId(replaceTransactionId, userId)
                    .filter(t -> t.getSource() == TransactionSource.CSV)
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy khoản sao kê cần thay"));
            // Re-check with what is being saved: the date or prices may have been edited since the match was shown.
            // The printed total also counts, so keeping pre-tax prices does not block replacing the bank row.
            boolean samePayment = PaymentMatching.matches(req.purchasedOn(), result.totalAmount(), row.getOccurredOn(), row.getAmount())
                    || receipt.getTotalAmount() != null
                    && PaymentMatching.matches(req.purchasedOn(), receipt.getTotalAmount(), row.getOccurredOn(), row.getAmount());
            if (!samePayment) {
                throw new BusinessException("BANK_ROW_MISMATCH",
                        "Khoản sao kê không còn khớp ngày hoặc số tiền của hóa đơn, bỏ chọn \"thay khoản sao kê\" rồi lưu lại");
            }
            transactions.delete(row);
        }
        receipt.setStatus(Receipt.Status.CONFIRMED);
        receipt.setPurchasedOn(req.purchasedOn());
        if (req.merchant() != null && !req.merchant().isBlank()) {
            receipt.setMerchant(req.merchant());
        }
        if (receipt.getTotalAmount() == null) {
            receipt.setTotalAmount(result.totalAmount());
        }
        return result;
    }
}
