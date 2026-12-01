package com.momoassistant.ingestion.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Makes receipt lines add up to the amount actually paid.
 * VAT invoices print unit prices before tax; e-commerce orders add shipping or subtract vouchers.
 * The difference is spread over lines in proportion to their amount (spec rule: the algorithm computes money,
 * not the AI). Pure Java, no Spring.
 */
public final class ReceiptPriceAdjuster {

    /** Larger gaps usually mean a missed or misread line, so we leave them to the user. */
    public static final int MAX_AUTO_PERCENT = 15;
    /**
     * Gaps the receipt does not explain are spread only when this small (rounding, "tiết kiệm" round-downs) or
     * when they match a VAT rate; anything else is probably a misread line and is shown to the user instead.
     */
    public static final int MAX_UNEXPLAINED_PERCENT = 2;
    private static final int[] VAT_RATES = {5, 8, 10};
    /** Printed subtotals can differ from the sum of lines by rounding. */
    private static final long ROUNDING_TOLERANCE = 1_000;

    private ReceiptPriceAdjuster() {}

    public record Line(int quantity, long unitPrice) {
        long amount() {
            return unitPrice * quantity;
        }
    }

    /**
     * @param unitPrices new unit price per line, same order as the input
     * @param vatPercent detected VAT rate when the gap matches 5/8/10 %, else null
     */
    public record Result(long[] unitPrices, long linesTotalBefore, long linesTotalAfter, Integer vatPercent) {
        public long difference() {
            return linesTotalAfter - linesTotalBefore;
        }
    }

    /**
     * The amount actually paid when the receipt prints no total: pre-tax lines + the VAT added on top.
     * A printed total is always kept. Supermarket receipts print VAT that is already inside the prices
     * ("Bao gom thue GTGT") and the AI sometimes reports it as added, so a total equal to the lines must never
     * get tax added again.
     *
     * @return {@code total} unchanged, unless it is missing and a positive added tax is known; then lines + tax
     */
    public static Long paidTotal(List<Line> lines, Long total, Long taxAmount) {
        if (taxAmount == null || taxAmount <= 0) {
            return total;
        }
        long before = lines.stream().mapToLong(Line::amount).sum();
        if (before <= 0) {
            return total;
        }
        return total == null ? before + taxAmount : total;
    }

    /**
     * True when lines + tax + shipping − vouchers, all as printed, add up to the total (Shopee/TikTok order
     * breakdowns): the gap is fees and vouchers, not a missed item.
     */
    public static boolean breakdownExplains(List<Line> lines, Long total, Long tax, Long shipping, Long discounts) {
        if (total == null || (tax == null && shipping == null && discounts == null)) {
            return false;
        }
        long before = lines.stream().mapToLong(Line::amount).sum();
        long expected = before + nz(tax) + nz(shipping) - nz(discounts);
        return before > 0 && expected > 0 && Math.abs(expected - total) <= ROUNDING_TOLERANCE;
    }

    private static long nz(Long v) {
        return v == null || v < 0 ? 0 : v;
    }

    /** @return null when no adjustment should be made automatically */
    public static Result adjust(List<Line> lines, Long total) {
        return adjust(lines, total, false);
    }

    /**
     * @param explained the receipt's own breakdown (tax, shipping, vouchers) accounts for the gap, so it is not
     *                  a misread line and may be spread even when larger than {@link #MAX_AUTO_PERCENT}
     */
    public static Result adjust(List<Line> lines, Long total, boolean explained) {
        long before = lines.stream().mapToLong(Line::amount).sum();
        if (total == null || total <= 0 || before <= 0 || total == before) {
            return null;
        }
        long gap = Math.abs(total - before);
        boolean small = gap * 100 <= (long) MAX_UNEXPLAINED_PERCENT * before || gap <= ROUNDING_TOLERANCE;
        boolean vat = gap * 100 <= (long) MAX_AUTO_PERCENT * before && detectVat(before, total) != null;
        if (!explained && !small && !vat) {
            return null;
        }

        long[] units = new long[lines.size()];
        BigDecimal ratio = BigDecimal.valueOf(total).divide(BigDecimal.valueOf(before), 12, RoundingMode.HALF_UP);
        for (int i = 0; i < units.length; i++) {
            long scaled = BigDecimal.valueOf(lines.get(i).unitPrice()).multiply(ratio)
                    .setScale(0, RoundingMode.HALF_UP).longValueExact();
            units[i] = Math.max(1, scaled);
        }

        // Rounding leaves a few dong; put them where they divide evenly, preferring single-unit lines.
        long residual = total - sum(lines, units);
        if (residual != 0) {
            int target = IntStream.range(0, units.length).boxed()
                    .filter(i -> residual % lines.get(i).quantity() == 0)
                    .filter(i -> units[i] + residual / lines.get(i).quantity() > 0)
                    .max(Comparator.<Integer>comparingInt(i -> lines.get(i).quantity() == 1 ? 1 : 0)
                            .thenComparingLong(i -> units[i] * lines.get(i).quantity()))
                    .orElse(-1);
            if (target >= 0) {
                units[target] += residual / lines.get(target).quantity();
            }
        }
        return new Result(units, before, sum(lines, units), detectVat(before, total));
    }

    static Integer detectVat(long before, long total) {
        long tolerance = Math.max(500, total / 2000);
        for (int rate : VAT_RATES) {
            long expected = Math.round(before * (100 + rate) / 100.0);
            if (Math.abs(expected - total) <= tolerance) {
                return rate;
            }
        }
        return null;
    }

    private static long sum(List<Line> lines, long[] units) {
        long s = 0;
        for (int i = 0; i < units.length; i++) {
            s += units[i] * lines.get(i).quantity();
        }
        return s;
    }
}
