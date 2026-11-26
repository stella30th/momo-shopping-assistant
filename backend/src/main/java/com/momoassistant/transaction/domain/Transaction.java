package com.momoassistant.transaction.domain;

import java.time.LocalDate;

import com.momoassistant.category.domain.Category;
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

@Entity
@Table(name = "transactions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Transaction extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionType type;

    /** Always positive whole VND; direction comes from {@link #type}. */
    @Column(nullable = false)
    private long amount;

    @Column(name = "occurred_on", nullable = false)
    private LocalDate occurredOn;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id")
    private Category category;

    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionSource source;

    @Column(name = "receipt_id")
    private Long receiptId;

    @Builder
    public Transaction(Long userId, TransactionType type, long amount, LocalDate occurredOn, Category category,
            String description, TransactionSource source, Long receiptId) {
        this.userId = userId;
        this.type = type;
        this.amount = amount;
        this.occurredOn = occurredOn;
        this.category = category;
        this.description = description;
        this.source = source;
        this.receiptId = receiptId;
    }
}
