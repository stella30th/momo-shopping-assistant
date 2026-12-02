package com.momoassistant.inventory.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import com.momoassistant.inventory.domain.CycleSource;
import com.momoassistant.inventory.domain.InventoryItem;
import com.momoassistant.inventory.domain.ItemStatus;
import com.momoassistant.inventory.domain.Product;

public final class InventoryDtos {

    public static final int RUNOUT_SOON_DAYS = 5;
    public static final int EXPIRY_SOON_DAYS = 7;

    private InventoryDtos() {}

    public enum Flag {
        RUNOUT_SOON,
        RUN_OUT,
        EXPIRY_SOON,
        EXPIRED
    }

    public record ItemDto(long id, long productId, String productName, String categoryCode, String categoryName,
            LocalDate purchasedOn, int quantity, long unitPrice, LocalDate expiryDate, LocalDate predictedRunoutOn,
            ItemStatus status, LocalDate finishedOn, long daysLeft, int percentLeft, int cycleDays,
            CycleSource cycleSource, List<Flag> flags) {

        public static ItemDto of(InventoryItem i, LocalDate today) {
            Product p = i.getProduct();
            LocalDate end = i.effectiveEndDate();
            long total = Math.max(1, ChronoUnit.DAYS.between(i.getPurchasedOn(), end));
            long left = ChronoUnit.DAYS.between(today, end);
            int percent = (int) Math.max(0, Math.min(100, left * 100 / total));

            List<Flag> flags = new ArrayList<>();
            if (i.isActive()) {
                long runout = ChronoUnit.DAYS.between(today, i.getPredictedRunoutOn());
                if (runout < 0) flags.add(Flag.RUN_OUT);
                else if (runout <= RUNOUT_SOON_DAYS) flags.add(Flag.RUNOUT_SOON);
                if (i.getExpiryDate() != null) {
                    long exp = ChronoUnit.DAYS.between(today, i.getExpiryDate());
                    if (exp < 0) flags.add(Flag.EXPIRED);
                    else if (exp <= EXPIRY_SOON_DAYS) flags.add(Flag.EXPIRY_SOON);
                }
            }
            return new ItemDto(i.getId(), p.getId(), p.getName(), p.getCategory().getCode(), p.getCategory().getName(),
                    i.getPurchasedOn(), i.getQuantity(), i.getUnitPrice(), i.getExpiryDate(), i.getPredictedRunoutOn(),
                    i.getStatus(), i.getFinishedOn(), left, percent, p.getCycleDays(), p.getCycleSource(), flags);
        }
    }

    public record ProductDetailDto(long id, String name, String categoryCode, String categoryName,
            BigDecimal sizeValue, String sizeUnit, int cycleDays, int defaultCycleDays, CycleSource cycleSource,
            int observationCount, Long lastUnitPrice, long averageUnitPrice, LocalDate nextPurchaseOn,
            List<ItemDto> history) {

        public static ProductDetailDto of(Product p, List<InventoryItem> history, LocalDate today) {
            // Average of what was actually paid: free gift units would drag it down.
            long avg = Math.round(history.stream().mapToLong(InventoryItem::getUnitPrice).filter(price -> price > 0)
                    .average().orElse(0));
            LocalDate next = history.stream().filter(InventoryItem::isActive)
                    .map(InventoryItem::effectiveEndDate).max(LocalDate::compareTo).orElse(null);
            return new ProductDetailDto(p.getId(), p.getName(), p.getCategory().getCode(), p.getCategory().getName(),
                    p.getSizeValue(), p.getSizeUnit(), p.getCycleDays(), p.defaultCycleDays(), p.getCycleSource(),
                    p.getObservationCount(), p.getLastUnitPrice(), avg, next,
                    history.stream().map(i -> ItemDto.of(i, today)).toList());
        }
    }
}
