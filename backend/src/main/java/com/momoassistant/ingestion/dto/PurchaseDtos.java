package com.momoassistant.ingestion.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.momoassistant.common.money.Vnd;
import com.momoassistant.inventory.domain.CycleLearner.Outcome;
import com.momoassistant.inventory.domain.CycleSource;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public final class PurchaseDtos {

    private PurchaseDtos() {}

    /** A confirmed purchase (manual form today; receipt/CSV review screens reuse it). */
    public record PurchaseRequest(
            @NotNull LocalDate purchasedOn,
            @Size(max = 200) String merchant,
            @NotEmpty @Size(max = 100) List<@Valid PurchaseLineRequest> items) {}

    public record PurchaseLineRequest(
            @NotBlank @Size(max = 200) String name,
            @NotBlank String categoryCode,
            @Min(value = 1, message = "Số lượng từ 1 đến 1000") @Max(value = 1000, message = "Số lượng từ 1 đến 1000") int quantity,
            @PositiveOrZero(message = Vnd.MSG_NOT_NEGATIVE) @Max(value = Vnd.MAX_AMOUNT, message = Vnd.MSG_MAX) long unitPrice,
            @Positive BigDecimal sizeValue,
            @Size(max = 10) String sizeUnit,
            LocalDate expiryDate,
            @Positive Integer suggestedCycleDays) {}

    public record PurchaseResult(long totalAmount, int transactionCount, List<LineResult> lines) {}

    /**
     * @param transactionId   null for a free (0đ) line: nothing was paid, so no spending is recorded
     * @param inventoryItemId null when the category is not a consumable (no cupboard entry)
     * @param learning        null for a first purchase
     */
    public record LineResult(String name, long amount, Long transactionId, Long inventoryItemId, Long productId,
            boolean newProduct, Integer previousCycleDays, Integer cycleDays, CycleSource cycleSource,
            Outcome learning, LocalDate predictedRunoutOn) {}
}
