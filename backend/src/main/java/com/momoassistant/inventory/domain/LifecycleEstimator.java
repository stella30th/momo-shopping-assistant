package com.momoassistant.inventory.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * Spec 6.1 — first-purchase lifecycle from category defaults, scaled by package size.
 * Pure function, no Spring dependencies.
 */
public final class LifecycleEstimator {

    public static final int FALLBACK_DAYS = 30;
    static final int MIN_DAYS = 1;
    static final int MAX_DAYS = 730;

    private LifecycleEstimator() {}

    /**
     * cycle = defaultDays × size / referenceSize (when both sizes are comparable), otherwise defaultDays.
     */
    public static int estimate(Integer defaultDays, BigDecimal referenceSize, String referenceUnit,
            BigDecimal size, String unit) {
        int base = defaultDays == null || defaultDays <= 0 ? FALLBACK_DAYS : defaultDays;
        BigDecimal ref = toBase(referenceSize, referenceUnit);
        BigDecimal actual = toBase(size, unit);
        if (ref == null || actual == null || ref.signum() <= 0 || actual.signum() <= 0
                || !sameDimension(referenceUnit, unit)) {
            return base;
        }
        int scaled = BigDecimal.valueOf(base).multiply(actual).divide(ref, 0, RoundingMode.HALF_UP).intValue();
        return clamp(scaled, MIN_DAYS, MAX_DAYS);
    }

    /** AI-suggested cycles are kept within [0.5×, 2×] of the rule-based estimate. */
    public static int clampSuggestion(Integer suggested, int estimate) {
        if (suggested == null || suggested <= 0) {
            return estimate;
        }
        return clamp(suggested, Math.max(MIN_DAYS, estimate / 2), estimate * 2);
    }

    static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    /** Converts to ml / g / pcs. Returns null for unknown units. */
    static BigDecimal toBase(BigDecimal value, String unit) {
        if (value == null || unit == null) {
            return null;
        }
        return switch (unit.toLowerCase(Locale.ROOT)) {
            case "ml", "g", "pcs" -> value;
            case "l" -> value.multiply(BigDecimal.valueOf(1000));
            case "kg" -> value.multiply(BigDecimal.valueOf(1000));
            default -> null;
        };
    }

    static boolean sameDimension(String a, String b) {
        return dimension(a) != null && dimension(a).equals(dimension(b));
    }

    private static String dimension(String unit) {
        if (unit == null) {
            return null;
        }
        return switch (unit.toLowerCase(Locale.ROOT)) {
            case "ml", "l" -> "volume";
            case "g", "kg" -> "mass";
            case "pcs" -> "count";
            default -> null;
        };
    }
}
