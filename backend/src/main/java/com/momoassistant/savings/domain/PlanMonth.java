package com.momoassistant.savings.domain;

import java.time.LocalDate;
import java.time.YearMonth;

import org.hibernate.annotations.ColumnTransformer;

import com.momoassistant.common.persistence.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** One month of one plan version: the forecast parts, what to save, and what was actually saved. */
@Entity
@Table(name = "savings_plan_months")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PlanMonth extends BaseEntity {

    @Column(name = "goal_id", nullable = false)
    private Long goalId;

    @Column(nullable = false)
    private int version;

    @Column(nullable = false)
    private LocalDate month;

    @Column(name = "income_fc", nullable = false)
    private long incomeFc;

    @Column(name = "fixed_fc", nullable = false)
    private long fixedFc;

    @Column(name = "living_fc", nullable = false)
    private long livingFc;

    @Column(name = "reorder_fc", nullable = false)
    private long reorderFc;

    @Column(nullable = false)
    private long capacity;

    @Column(name = "planned_amount", nullable = false)
    private long plannedAmount;

    /** Set when the month is closed: income − spending, never negative. */
    @Column(name = "actual_amount")
    private Long actualAmount;

    /** JSON list of the repurchases expected this month (for the explanation). */
    @Column(name = "reorder_items", columnDefinition = "jsonb", nullable = false)
    @ColumnTransformer(write = "?::jsonb")
    private String reorderItems;

    @Builder
    public PlanMonth(Long goalId, int version, YearMonth month, long incomeFc, long fixedFc, long livingFc,
            long reorderFc, long capacity, long plannedAmount, Long actualAmount, String reorderItems) {
        this.goalId = goalId;
        this.version = version;
        this.month = month.atDay(1);
        this.incomeFc = incomeFc;
        this.fixedFc = fixedFc;
        this.livingFc = livingFc;
        this.reorderFc = reorderFc;
        this.capacity = capacity;
        this.plannedAmount = plannedAmount;
        this.actualAmount = actualAmount;
        this.reorderItems = reorderItems == null ? "[]" : reorderItems;
    }

    public YearMonth yearMonth() {
        return YearMonth.from(month);
    }

    /** Same month carried into a new version with a different planned amount. */
    public PlanMonth copyWithPlanned(int newVersion, long planned) {
        return new PlanMonth(goalId, newVersion, yearMonth(), incomeFc, fixedFc, livingFc, reorderFc, capacity,
                planned, actualAmount, reorderItems);
    }

    /** Same month carried into a new version, optionally with the closed result. */
    public PlanMonth copyTo(int newVersion, Long actual) {
        return new PlanMonth(goalId, newVersion, yearMonth(), incomeFc, fixedFc, livingFc, reorderFc, capacity,
                plannedAmount, actual, reorderItems);
    }
}
