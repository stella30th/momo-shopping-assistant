package com.momoassistant.inventory.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.momoassistant.category.domain.Category;
import com.momoassistant.common.web.BusinessException;
import com.momoassistant.common.web.NotFoundException;
import com.momoassistant.inventory.domain.CycleLearner;
import com.momoassistant.inventory.domain.CycleLearner.Outcome;
import com.momoassistant.inventory.domain.InventoryItem;
import com.momoassistant.inventory.domain.ItemStatus;
import com.momoassistant.inventory.domain.LifecycleEstimator;
import com.momoassistant.inventory.domain.NameNormalizer;
import com.momoassistant.inventory.domain.Product;
import com.momoassistant.inventory.repository.InventoryItemRepository;
import com.momoassistant.inventory.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private final ProductRepository products;
    private final InventoryItemRepository items;

    /** One consumable line from a purchase (manual, receipt or CSV). */
    public record PurchaseLine(String name, Category category, int quantity, long unitPrice,
            BigDecimal sizeValue, String sizeUnit, LocalDate expiryDate, Integer suggestedCycleDays) {}

    /**
     * @param learning      null for a brand-new product
     * @param previousCycle cycle before this purchase (equals new cycle when nothing was learned)
     */
    public record RecordResult(InventoryItem item, Product product, boolean newProduct, Outcome learning,
            int previousCycle) {}

    /**
     * Adds a purchase to the cupboard. For a repeat purchase, closes the previous item and learns the
     * cycle (spec 6.2); a too-early repeat is treated as stockpiling and queued after the current one.
     */
    @Transactional
    public RecordResult recordPurchase(long userId, PurchaseLine line, LocalDate purchasedOn, Long transactionId) {
        String normalized = NameNormalizer.normalize(line.name());
        if (normalized.isEmpty()) {
            throw new BusinessException("INVALID_NAME", "Tên món không hợp lệ");
        }
        Product existing = products.findByUserIdAndNormalizedName(userId, normalized).orElse(null);
        boolean isNew = existing == null;
        Product product = isNew ? products.save(newProduct(userId, line)) : existing;
        int previousCycle = product.getCycleDays();
        Outcome learning = null;
        LocalDate start = purchasedOn;

        if (!isNew) {
            List<InventoryItem> active = items.findByProductIdAndStatusOrderByPurchasedOnAsc(product.getId(), ItemStatus.ACTIVE);
            if (!active.isEmpty()) {
                InventoryItem latest = active.getLast();
                long elapsed = ChronoUnit.DAYS.between(latest.getPurchasedOn(), purchasedOn);
                var result = CycleLearner.learn(product.getCycleDays(), elapsed, latest.getQuantity());
                learning = result.outcome();
                if (learning == Outcome.TOO_EARLY) {
                    // Stockpiling: the new unit starts when the current one runs out.
                    if (latest.getPredictedRunoutOn().isAfter(start)) {
                        start = latest.getPredictedRunoutOn();
                    }
                } else {
                    active.forEach(i -> i.close(ItemStatus.USED_UP, purchasedOn));
                    if (learning == Outcome.ACCEPTED) {
                        product.applyLearnedCycle(result.cycleDays());
                    }
                }
            }
        }
        if (line.unitPrice() > 0) {
            // A free gift line must not become "the price of this product" for forecasts and the price check.
            product.setLastUnitPrice(line.unitPrice());
        }

        InventoryItem item = items.save(InventoryItem.builder()
                .userId(userId)
                .product(product)
                .transactionId(transactionId)
                .purchasedOn(purchasedOn)
                .quantity(line.quantity())
                .unitPrice(line.unitPrice())
                .expiryDate(line.expiryDate())
                .predictedRunoutOn(start.plusDays((long) product.getCycleDays() * line.quantity()))
                .build());
        return new RecordResult(item, product, isNew, learning, previousCycle);
    }

    @Transactional(readOnly = true)
    public List<InventoryItem> activeItems(long userId) {
        return items.findByUserIdAndStatusOrderByPredictedRunoutOnAsc(userId, ItemStatus.ACTIVE);
    }

    @Transactional(readOnly = true)
    public Product product(long userId, long productId) {
        return products.findByIdAndUserId(productId, userId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy món"));
    }

    @Transactional(readOnly = true)
    public List<InventoryItem> history(long productId) {
        return items.findByProductIdOrderByPurchasedOnDesc(productId);
    }

    /** "Đã dùng hết": closes the item and learns from how long it actually lasted. */
    @Transactional
    public InventoryItem finish(long userId, long itemId, LocalDate today) {
        InventoryItem item = activeItem(userId, itemId);
        Product product = item.getProduct();
        long elapsed = ChronoUnit.DAYS.between(item.getPurchasedOn(), today);
        var result = CycleLearner.learn(product.getCycleDays(), elapsed, item.getQuantity());
        if (result.outcome() == Outcome.ACCEPTED) {
            product.applyLearnedCycle(result.cycleDays());
        }
        item.close(ItemStatus.USED_UP, today);
        return item;
    }

    @Transactional
    public InventoryItem discard(long userId, long itemId, LocalDate today) {
        InventoryItem item = activeItem(userId, itemId);
        item.close(ItemStatus.DISCARDED, today);
        return item;
    }

    private InventoryItem activeItem(long userId, long itemId) {
        InventoryItem item = items.findByIdAndUserId(itemId, userId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy món trong tủ"));
        if (!item.isActive()) {
            throw new BusinessException("ITEM_NOT_ACTIVE", "Món này đã được đóng trước đó");
        }
        return item;
    }

    private static Product newProduct(long userId, PurchaseLine line) {
        Category c = line.category();
        int estimate = LifecycleEstimator.estimate(c.getDefaultDaysPerUnit(), c.getReferenceSize(), c.getSizeUnit(),
                line.sizeValue(), line.sizeUnit());
        int cycle = LifecycleEstimator.clampSuggestion(line.suggestedCycleDays(), estimate);
        return new Product(userId, c, line.name().trim(), line.sizeValue(), line.sizeUnit(), cycle);
    }
}
