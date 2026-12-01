package com.momoassistant.ingestion.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.momoassistant.ingestion.domain.OverlapDeduplicator.Line;

class OverlapDeduplicatorTest {

    /** Co.opmart sample_3.1 + 3.2: NESCAFE and Bot chien appear at the end of photo 1 and the top of photo 2. */
    private static final List<Line> COOPMART = List.of(
            new Line("trung ga coop select", 1, 24_900),
            new Line("nescafe ice roast", 1, 28_000),
            new Line("botchien nckd trthong maggi4", 1, 8_500),
            new Line("nescafe ice roast", 1, 28_000),
            new Line("botchien nckd trthong maggi4", 1, 8_500),
            new Line("goi tua co coop select", 1, 299_000));

    @Test
    void overlapRepeatsAreDroppedWhenTheTotalProvesIt() {
        long paid = 24_900 + 28_000 + 8_500 + 299_000;
        assertEquals(List.of(3, 4), OverlapDeduplicator.duplicatesToDrop(COOPMART, paid));
    }

    @Test
    void productReallyBoughtTwiceIsKept() {
        long paid = 24_900 + 2 * 28_000 + 2 * 8_500 + 299_000;
        assertTrue(OverlapDeduplicator.duplicatesToDrop(COOPMART, paid).isEmpty());
    }

    @Test
    void onlyTheRepeatThatMatchesTheExcessIsDropped() {
        // Two NESCAFE really bought, but the bột chiên line was photographed twice.
        long paid = 24_900 + 2 * 28_000 + 8_500 + 299_000;
        assertEquals(List.of(4), OverlapDeduplicator.duplicatesToDrop(COOPMART, paid));
    }

    @Test
    void nothingIsDroppedWithoutAPrintedTotal() {
        assertTrue(OverlapDeduplicator.duplicatesToDrop(COOPMART, null).isEmpty());
    }

    @Test
    void sameLineTranscribedDifferentlyInEachPhotoStillMatches() {
        var lines = List.of(
                new Line("nescafe ice roast ht n c10gx", 1, 28_000),
                new Line("nescafe ice roast ht n", 1, 28_000),
                new Line("goi tua co coop select", 1, 299_000));
        assertEquals(List.of(1), OverlapDeduplicator.duplicatesToDrop(lines, 327_000L));
    }
}
