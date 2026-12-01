package com.momoassistant.savings.domain;

import java.time.LocalDate;
import java.time.YearMonth;

import com.momoassistant.common.persistence.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "savings_goals")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SavingsGoal extends BaseEntity {

    public enum Status { ACTIVE, DONE, CANCELLED }

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String name;

    @Column(name = "target_amount", nullable = false)
    private long targetAmount;

    /** First day of the first month. */
    @Column(name = "start_month", nullable = false)
    private LocalDate startMonth;

    @Column(nullable = false)
    private short months;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.ACTIVE;

    @Setter
    @Column(name = "current_version", nullable = false)
    private int currentVersion = 1;

    public SavingsGoal(Long userId, String name, long targetAmount, YearMonth start, int months) {
        this.userId = userId;
        this.name = name;
        this.targetAmount = targetAmount;
        this.startMonth = start.atDay(1);
        this.months = (short) months;
    }

    public YearMonth firstMonth() {
        return YearMonth.from(startMonth);
    }

    public YearMonth lastMonth() {
        return firstMonth().plusMonths(months - 1L);
    }

    public boolean covers(YearMonth m) {
        return !m.isBefore(firstMonth()) && !m.isAfter(lastMonth());
    }
}
