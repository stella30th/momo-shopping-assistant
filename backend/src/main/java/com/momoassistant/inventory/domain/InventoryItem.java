package com.momoassistant.inventory.domain;

import java.time.LocalDate;

import com.momoassistant.common.persistence.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** One purchase of one product sitting in the user's cupboard. */
@Entity
@Table(name = "inventory_items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InventoryItem extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    @Column(name = "transaction_id")
    private Long transactionId;

    @Column(name = "purchased_on", nullable = false)
    private LocalDate purchasedOn;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "unit_price", nullable = false)
    private long unitPrice;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @Column(name = "predicted_runout_on", nullable = false)
    private LocalDate predictedRunoutOn;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ItemStatus status = ItemStatus.ACTIVE;

    @Column(name = "finished_on")
    private LocalDate finishedOn;

    @Builder
    public InventoryItem(Long userId, Product product, Long transactionId, LocalDate purchasedOn, int quantity,
            long unitPrice, LocalDate expiryDate, LocalDate predictedRunoutOn) {
        this.userId = userId;
        this.product = product;
        this.transactionId = transactionId;
        this.purchasedOn = purchasedOn;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.expiryDate = expiryDate;
        this.predictedRunoutOn = predictedRunoutOn;
    }

    public boolean isActive() {
        return status == ItemStatus.ACTIVE;
    }

    public void close(ItemStatus newStatus, LocalDate on) {
        this.status = newStatus;
        this.finishedOn = on;
    }

    /** Earliest of predicted run-out and expiry: when the user must buy again. */
    public LocalDate effectiveEndDate() {
        return expiryDate != null && expiryDate.isBefore(predictedRunoutOn) ? expiryDate : predictedRunoutOn;
    }
}
