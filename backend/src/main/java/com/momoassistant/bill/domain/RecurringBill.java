package com.momoassistant.bill.domain;

import java.time.LocalDate;

import com.momoassistant.category.domain.Category;
import com.momoassistant.common.persistence.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "recurring_bills")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RecurringBill extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private long amount;

    @Column(name = "day_of_month", nullable = false)
    private short dayOfMonth;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(nullable = false)
    private boolean active = true;

    /**
     * 1st of the latest month whose payment is already accounted for (see V4 migration); the demo time travel
     * only records months after it. Null: unknown, nothing is accounted for.
     */
    @Column(name = "last_settled_month")
    private LocalDate lastSettledMonth;

    public RecurringBill(Long userId) {
        this.userId = userId;
    }
}
