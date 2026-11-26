package com.momoassistant.inventory.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class LifecycleEstimatorTest {

    private static final BigDecimal REF_400 = BigDecimal.valueOf(400);

    @Test
    void scalesBySizeInSameUnit() {
        // shampoo: 45 days per 400ml → 650ml ≈ 73 days
        assertEquals(73, LifecycleEstimator.estimate(45, REF_400, "ml", BigDecimal.valueOf(650), "ml"));
    }

    @Test
    void convertsLitresAndKilograms() {
        assertEquals(90, LifecycleEstimator.estimate(45, REF_400, "ml", new BigDecimal("0.8"), "l"));
        assertEquals(42, LifecycleEstimator.estimate(35, BigDecimal.valueOf(3000), "g", new BigDecimal("3.6"), "kg"));
    }

    @Test
    void fallsBackToDefaultWhenSizeMissingOrIncompatible() {
        assertEquals(45, LifecycleEstimator.estimate(45, REF_400, "ml", null, null));
        assertEquals(45, LifecycleEstimator.estimate(45, REF_400, "ml", BigDecimal.valueOf(500), "g"));
        assertEquals(10, LifecycleEstimator.estimate(10, null, null, BigDecimal.valueOf(200), "g"));
    }

    @Test
    void fallsBackWhenCategoryHasNoDefault() {
        assertEquals(LifecycleEstimator.FALLBACK_DAYS, LifecycleEstimator.estimate(null, null, null, null, null));
    }

    @Test
    void clampsAiSuggestionToHalfAndDouble() {
        assertEquals(60, LifecycleEstimator.clampSuggestion(null, 60));
        assertEquals(50, LifecycleEstimator.clampSuggestion(50, 60));
        assertEquals(30, LifecycleEstimator.clampSuggestion(5, 60));
        assertEquals(120, LifecycleEstimator.clampSuggestion(400, 60));
    }
}
