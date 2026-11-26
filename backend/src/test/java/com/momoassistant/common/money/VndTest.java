package com.momoassistant.common.money;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class VndTest {

    @Test
    void roundDownToStep() {
        assertEquals(1_230_000, Vnd.roundDown(1_234_567, 10_000));
        assertEquals(0, Vnd.roundDown(9_999, 10_000));
        assertEquals(-10_000, Vnd.roundDown(-1, 10_000));
    }

    @Test
    void percentUsesIntegerMath() {
        assertEquals(750_000, Vnd.percent(15_000_000, 5));
    }

    @Test
    void rejectsNonPositiveStep() {
        assertThrows(IllegalArgumentException.class, () -> Vnd.roundDown(100, 0));
    }
}
