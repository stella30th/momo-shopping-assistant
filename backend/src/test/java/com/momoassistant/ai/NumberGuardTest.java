package com.momoassistant.ai;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NumberGuardTest {

    private static final String FACTS = "{\"price\":450000,\"over\":250000,\"runoutOn\":\"2026-12-05\",\"percentLeft\":45}";

    @Test
    void acceptsNumbersWrittenWithSeparatorsAndDates() {
        assertTrue(NumberGuard.onlyKnownNumbers("Giá 450.000đ vượt 250.000đ, dự kiến hết 05/12/2026, còn 45%.", FACTS));
    }

    @Test
    void rejectsAnInventedNumber() {
        assertFalse(NumberGuard.onlyKnownNumbers("Bạn sẽ tiết kiệm 500.000đ.", FACTS));
    }

    @Test
    void textWithoutNumbersIsFine() {
        assertTrue(NumberGuard.onlyKnownNumbers("Bạn có thể mua.", FACTS));
    }
}
