package com.momoassistant.savings.domain;

import com.momoassistant.common.persistence.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** One version of a savings plan (spec 6.6): v1 on creation, a new one on every rebalance. */
@Entity
@Table(name = "savings_plan_versions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PlanVersion extends BaseEntity {

    public enum Reason { INITIAL, MONTH_CLOSED, OVERSPEND, MANUAL }

    @Column(name = "goal_id", nullable = false)
    private Long goalId;

    @Column(nullable = false)
    private int version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Reason reason;

    private String note;

    public PlanVersion(Long goalId, int version, Reason reason, String note) {
        this.goalId = goalId;
        this.version = version;
        this.reason = reason;
        this.note = note;
    }
}
