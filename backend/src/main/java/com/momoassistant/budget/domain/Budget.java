package com.momoassistant.budget.domain;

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
@Table(name = "budgets")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Budget extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id")
    private Category category;

    /** First day of the month. */
    @Column(nullable = false)
    private LocalDate month;

    @Setter
    @Column(name = "limit_amount", nullable = false)
    private long limitAmount;

    public Budget(Long userId, Category category, LocalDate month, long limitAmount) {
        this.userId = userId;
        this.category = category;
        this.month = month;
        this.limitAmount = limitAmount;
    }
}
