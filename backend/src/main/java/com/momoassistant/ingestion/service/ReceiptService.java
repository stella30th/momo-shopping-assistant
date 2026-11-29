package com.momoassistant.ingestion.service;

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
import com.momoassistant.ingestion.domain.Receipt;
import com.momoassistant.ingestion.dto.PurchaseDtos.PurchaseRequest;
import com.momoassistant.ingestion.dto.PurchaseDtos.PurchaseResult;
import com.momoassistant.ingestion.dto.ReceiptDtos.DraftLine;
import com.momoassistant.ingestion.dto.ReceiptDtos.ReceiptDraft;
import com.momoassistant.ingestion.dto.ReceiptDtos.Warning;
import com.momoassistant.ingestion.repository.ReceiptRepository;
import com.momoassistant.inventory.domain.LifecycleEstimator;
import com.momoassistant.inventory.domain.NameNormalizer;
import com.momoassistant.inventory.domain.Product;
import com.momoassistant.inventory.repository.ProductRepository;
import com.momoassistant.transaction.domain.TransactionSource;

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

    private final UploadStorage storage;
    private final ReceiptRepository receipts;
    private final ReceiptExtractor extractor;
    private final CategoryService categories;
    private final ProductRepository products;
    private final PurchaseService purchases;
    private final AppClock clock;

    public ReceiptDraft upload(long userId, MultipartFile file) {
        UploadStorage.Stored stored = storage.saveImage(userId, file);
        Receipt receipt = receipts.save(new Receipt(userId, stored.relativePath()));

        List<Category> cats = categories.list().stream().filter(c -> !"INCOME".equals(c.getCode())).toList();
        List<Product> owned = products.findByUserIdOrderByNameAsc(userId);
        var today = clock.today(userId);

        ExtractedReceipt extracted;
        try {
            extracted = extractor.extract(stored.mimeType(), stored.bytes(),
                    cats.stream().map(c -> new CategoryOption(c.getCode(), c.getName(), c.isConsumable())).toList(),
                    owned.stream().map(Product::getName).toList(), today);
        } catch (AiUnavailableException e) {
            log.warn("Receipt {} not parsed: {}", receipt.getId(), e.getMessage());
            receipt.setStatus(Receipt.Status.FAILED);
            receipts.save(receipt);
            return new ReceiptDraft(receipt.getId(), null, today, null, 0, List.of(),
                    List.of(Warning.AI_FAILED));
        }

        receipt.setStatus(Receipt.Status.PARSED);
        receipt.setMerchant(extracted.merchant());
        receipt.setPurchasedOn(extracted.purchasedOn());
        receipt.setTotalAmount(extracted.total());
        receipt.setAiRawJson(extracted.rawJson());
        receipts.save(receipt);

        return buildDraft(receipt.getId(), extracted, cats, owned, today);
    }

    /** Turns AI output into a safe draft: valid categories, clamped cycles, matched cupboard products. */
    static ReceiptDraft buildDraft(long receiptId, ExtractedReceipt ex, List<Category> cats, List<Product> owned,
            java.time.LocalDate today) {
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
                    match != null ? match.getCycleDays() : null));
        }

        long linesTotal = lines.stream().mapToLong(d -> d.unitPrice() * d.quantity()).sum();
        List<Warning> warnings = new ArrayList<>();
        if (lines.isEmpty()) {
            warnings.add(Warning.NO_ITEMS);
        }
        if (ex.total() != null && Math.abs(ex.total() - linesTotal) > Math.max(1_000, ex.total() / 100)) {
            warnings.add(Warning.TOTAL_MISMATCH);
        }
        if (ex.purchasedOn() == null) {
            warnings.add(Warning.DATE_MISSING);
        }
        var date = ex.purchasedOn() == null || ex.purchasedOn().isAfter(today) ? today : ex.purchasedOn();
        return new ReceiptDraft(receiptId, ex.merchant(), date, ex.total(), linesTotal, lines, warnings);
    }

    @Transactional
    public PurchaseResult confirm(long userId, long receiptId, PurchaseRequest req) {
        Receipt receipt = receipts.findByIdAndUserId(receiptId, userId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy hóa đơn"));
        if (receipt.getStatus() == Receipt.Status.CONFIRMED) {
            throw new BusinessException("RECEIPT_CONFIRMED", "Hóa đơn này đã được lưu", HttpStatus.CONFLICT);
        }
        PurchaseResult result = purchases.save(userId, req, TransactionSource.RECEIPT, receipt.getId());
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
