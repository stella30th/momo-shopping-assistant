package com.momoassistant.ingestion.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class ReceiptDateTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 2);

    @Test
    void pastDateIsKept() {
        assertEquals(LocalDate.of(2024, 8, 27), ReceiptService.purchaseDate(LocalDate.of(2024, 8, 27), TODAY));
    }

    @Test
    void yearlessDateInTheFutureMeansLastYear() {
        // TikTok "Đã giao vào 29 tháng 8" read as next August → the August that already happened.
        assertEquals(LocalDate.of(2026, 8, 29), ReceiptService.purchaseDate(LocalDate.of(2027, 8, 29), TODAY));
    }

    @Test
    void farFutureOrMissingFallsBackToToday() {
        assertEquals(TODAY, ReceiptService.purchaseDate(LocalDate.of(2030, 1, 1), TODAY));
        assertEquals(TODAY, ReceiptService.purchaseDate(null, TODAY));
    }
}
