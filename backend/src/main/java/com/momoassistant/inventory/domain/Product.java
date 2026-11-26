package com.momoassistant.inventory.domain;

import java.math.BigDecimal;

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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A user's own product, used to recognise repeat purchases. */
@Entity
@Table(name = "products")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(nullable = false)
    private String name;

    @Column(name = "normalized_name", nullable = false)
    private String normalizedName;

    @Column(name = "size_value", precision = 10, scale = 2)
    private BigDecimal sizeValue;

    @Column(name = "size_unit")
    private String sizeUnit;

    @Column(name = "cycle_days", nullable = false)
    private int cycleDays;

    @Enumerated(EnumType.STRING)
    @Column(name = "cycle_source", nullable = false)
    private CycleSource cycleSource = CycleSource.DEFAULT;

    @Column(name = "observation_count", nullable = false)
    private int observationCount;

    @Setter
    @Column(name = "last_unit_price")
    private Long lastUnitPrice;

    public Product(Long userId, Category category, String name, BigDecimal sizeValue, String sizeUnit, int cycleDays) {
        this.userId = userId;
        this.category = category;
        this.name = name;
        this.normalizedName = NameNormalizer.normalize(name);
        this.sizeValue = sizeValue;
        this.sizeUnit = sizeUnit;
        this.cycleDays = cycleDays;
    }

    public void applyLearnedCycle(int newCycleDays) {
        this.cycleDays = newCycleDays;
        this.cycleSource = CycleSource.LEARNED;
        this.observationCount++;
    }

    /** Rule-based cycle from the category, used for display ("default vs learned"). */
    public int defaultCycleDays() {
        return LifecycleEstimator.estimate(category.getDefaultDaysPerUnit(), category.getReferenceSize(),
                category.getSizeUnit(), sizeValue, sizeUnit);
    }
}
