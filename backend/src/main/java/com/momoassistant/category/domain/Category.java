package com.momoassistant.category.domain;

import java.math.BigDecimal;

import com.momoassistant.common.persistence.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** System category (seeded by Flyway, read-only at runtime). */
@Entity
@Table(name = "categories")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Category extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private String name;

    @Column(name = "is_consumable", nullable = false)
    private boolean consumable;

    @Column(name = "default_days_per_unit")
    private Integer defaultDaysPerUnit;

    @Column(name = "reference_size", precision = 10, scale = 2)
    private BigDecimal referenceSize;

    @Column(name = "size_unit")
    private String sizeUnit;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Elasticity elasticity;
}
