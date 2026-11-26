package com.momoassistant.common.money;

/**
 * Money helpers. All amounts are whole VND stored as long — never float/double.
 */
public final class Vnd {

    private Vnd() {}

    /** Rounds down to a multiple of {@code step}, e.g. roundDown(1_234_567, 10_000) = 1_230_000. */
    public static long roundDown(long amount, long step) {
        if (step <= 0) {
            throw new IllegalArgumentException("step must be positive");
        }
        return Math.floorDiv(amount, step) * step;
    }

    /** Percentage of an amount, rounded down, using integer math only. */
    public static long percent(long amount, int percent) {
        return Math.floorDiv(Math.multiplyExact(amount, percent), 100);
    }
}
