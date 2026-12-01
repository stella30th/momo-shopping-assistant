package com.momoassistant.common.money;

/**
 * Money helpers. All amounts are whole VND stored as long — never float/double.
 */
public final class Vnd {

    /** Upper bound for any amount a user types (10 tỷ đ). Keeps sums far from long overflow. */
    public static final long MAX_AMOUNT = 10_000_000_000L;

    public static final String MSG_POSITIVE = "Số tiền phải lớn hơn 0";
    public static final String MSG_NOT_NEGATIVE = "Số tiền không được âm";
    public static final String MSG_MAX = "Số tiền tối đa là 10.000.000.000đ";

    private Vnd() {}

    /** Rounds down to a multiple of {@code step}, e.g. roundDown(1_234_567, 10_000) = 1_230_000. */
    public static long roundDown(long amount, long step) {
        if (step <= 0) {
            throw new IllegalArgumentException("step must be positive");
        }
        return Math.floorDiv(amount, step) * step;
    }

    /** Vietnamese display format: 1234567 → "1.234.567đ". */
    public static String format(long amount) {
        return String.format("%,d", amount).replace(',', '.') + "đ";
    }

    /** Percentage of an amount, rounded down, using integer math only. */
    public static long percent(long amount, int percent) {
        return Math.floorDiv(Math.multiplyExact(amount, percent), 100);
    }
}
