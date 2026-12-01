package com.momoassistant.ingestion.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.momoassistant.ingestion.domain.ReceiptPriceAdjuster.Line;

class ReceiptPriceAdjusterTest {

    /** Hasaki VAT invoice from Tân's test: pre-tax lines 734.260đ, paid 793.000đ (VAT 8%). */
    private static final List<Line> HASAKI = List.of(
            new Line(1, 97_222),
            new Line(6, 25_463),
            new Line(4, 103_704),
            new Line(3, 17_901),
            new Line(1, 15_741));

    private static long total(List<Line> lines, long[] units) {
        long s = 0;
        for (int i = 0; i < units.length; i++) {
            s += units[i] * lines.get(i).quantity();
        }
        return s;
    }

    @Test
    void hasakiInvoiceAddsUpToAmountPaid() {
        var r = ReceiptPriceAdjuster.adjust(HASAKI, 793_000L);
        assertEquals(734_260, r.linesTotalBefore());
        assertEquals(793_000, r.linesTotalAfter());
        assertEquals(793_000, total(HASAKI, r.unitPrices()));
        assertEquals(8, r.vatPercent());
        assertEquals(58_740, r.difference());
        // each line grows by ~8%
        assertTrue(Math.abs(r.unitPrices()[2] - 112_000) <= 1, "got " + r.unitPrices()[2]);
    }

    @Test
    void voucherDiscountScalesDownWhenItIsPrinted() {
        var lines = List.of(new Line(1, 200_000), new Line(2, 50_000));
        assertNull(ReceiptPriceAdjuster.adjust(lines, 270_000L), "an unexplained 10% gap may be a misread line");
        assertTrue(ReceiptPriceAdjuster.breakdownExplains(lines, 270_000L, null, null, 30_000L));
        var r = ReceiptPriceAdjuster.adjust(lines, 270_000L, true);
        assertEquals(270_000, total(lines, r.unitPrices()));
        assertNull(r.vatPercent());
    }

    @Test
    void largeGapIsLeftToTheUser() {
        assertNull(ReceiptPriceAdjuster.adjust(List.of(new Line(1, 100_000)), 200_000L));
    }

    @Test
    void nothingToDoWhenTotalsMatchOrTotalMissing() {
        assertNull(ReceiptPriceAdjuster.adjust(List.of(new Line(1, 100_000)), 100_000L));
        assertNull(ReceiptPriceAdjuster.adjust(List.of(new Line(1, 100_000)), null));
    }

    @Test
    void residualGoesToALineItDividesEvenly() {
        // 3 × 33.333 = 99.999 → total 107.999 with 8% cannot split evenly across qty 3 only;
        // a single-unit line absorbs the remainder.
        var lines = List.of(new Line(3, 33_333), new Line(1, 10_001));
        var r = ReceiptPriceAdjuster.adjust(lines, 118_800L);
        assertEquals(118_800, total(lines, r.unitPrices()));
    }

    /** Pantone invoice from Tân's test: one line 6.000.000đ, VAT 10% printed separately. */
    private static final List<Line> PANTONE = List.of(new Line(1, 6_000_000));

    @Test
    void vatInvoiceWithPrintedFinalTotalIsSpread() {
        var r = ReceiptPriceAdjuster.adjust(PANTONE, ReceiptPriceAdjuster.paidTotal(PANTONE, 6_480_000L, 480_000L));
        assertEquals(6_480_000, r.unitPrices()[0]);
        assertEquals(8, r.vatPercent());
    }

    @Test
    void totalEqualToTheLinesNeverGetsTaxAddedAgain() {
        // Co.opmart sample_3.2: the AI flagged the included "Bao gom thue GTGT" as added tax.
        assertEquals(6_000_000L, ReceiptPriceAdjuster.paidTotal(PANTONE, 6_000_000L, 600_000L));
    }

    @Test
    void missingTotalIsLinesPlusTax() {
        assertEquals(6_480_000L, ReceiptPriceAdjuster.paidTotal(PANTONE, null, 480_000L));
    }

    @Test
    void printedFinalTotalIsKeptWhenItAlreadyDiffersFromTheLines() {
        // Shipping on top of VAT: the printed final total wins.
        assertEquals(6_630_000L, ReceiptPriceAdjuster.paidTotal(PANTONE, 6_630_000L, 600_000L));
        assertEquals(6_000_000L, ReceiptPriceAdjuster.paidTotal(PANTONE, 6_000_000L, null));
    }

    @Test
    void shopeeVouchersBeyondTheLimitAreSpreadWhenTheBreakdownAddsUp() {
        // sample_shopee_1.2: 225.000 + ship 37.700 − (37.700 + 33.000 + 5.000) = 187.000 (−17%)
        var lines = List.of(new Line(1, 225_000));
        assertNull(ReceiptPriceAdjuster.adjust(lines, 187_000L));
        assertTrue(ReceiptPriceAdjuster.breakdownExplains(lines, 187_000L, null, 37_700L, 75_700L));
        assertEquals(187_000, ReceiptPriceAdjuster.adjust(lines, 187_000L, true).unitPrices()[0]);
    }

    @Test
    void tiktokShippingOnTopIsSpread() {
        // sample_tiktok_1.2: 66.000 + ship 71.000 − 35.000 = 102.000 (+55%)
        var lines = List.of(new Line(1, 66_000));
        assertTrue(ReceiptPriceAdjuster.breakdownExplains(lines, 102_000L, null, 71_000L, 35_000L));
        assertEquals(102_000, ReceiptPriceAdjuster.adjust(lines, 102_000L, true).unitPrices()[0]);
    }

    @Test
    void unexplainedGapStaysWithTheUser() {
        var lines = List.of(new Line(1, 66_000));
        assertFalse(ReceiptPriceAdjuster.breakdownExplains(lines, 102_000L, null, null, null));
        assertFalse(ReceiptPriceAdjuster.breakdownExplains(lines, 102_000L, null, 10_000L, null));
    }

    @Test
    void includedVatIsNotAddedAgain() {
        // Co.opmart prints "Bao gom thue GTGT": the AI must return no added tax, and the total stays as printed.
        var lines = List.of(new Line(1, 1_142_808));
        assertEquals(1_142_808L, ReceiptPriceAdjuster.paidTotal(lines, 1_142_808L, null));
    }

    @Test
    void unexplainedGapThatIsNotVatIsLeftToTheUser() {
        // Co.opmart run where the AI took the price per kg for two weighed items: lines 1.175.100, paid 1.142.808.
        var lines = List.of(new Line(1, 1_141_600), new Line(1, 33_500));
        assertNull(ReceiptPriceAdjuster.adjust(lines, 1_142_808L));
    }

    @Test
    void roundingDownIsStillSpread() {
        // Bách Hóa Xanh rounds 62.242 down to 62.000.
        var lines = List.of(new Line(1, 22_504), new Line(1, 5_928), new Line(1, 33_810));
        assertEquals(62_000, total(lines, ReceiptPriceAdjuster.adjust(lines, 62_000L).unitPrices()));
    }
}
