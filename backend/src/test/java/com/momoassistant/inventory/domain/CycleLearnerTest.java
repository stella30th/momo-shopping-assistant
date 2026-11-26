package com.momoassistant.inventory.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.momoassistant.inventory.domain.CycleLearner.Outcome;

class CycleLearnerTest {

    @Test
    void blendsObservationWithEwma() {
        var r = CycleLearner.learn(50, 44, 1);
        assertEquals(Outcome.ACCEPTED, r.outcome());
        assertEquals(47, r.cycleDays()); // 0.5*44 + 0.5*50
    }

    @Test
    void dividesByQuantity() {
        var r = CycleLearner.learn(30, 80, 2); // 40 days per unit
        assertEquals(Outcome.ACCEPTED, r.outcome());
        assertEquals(35, r.cycleDays());
    }

    @Test
    void tooEarlyIsStockpiling() {
        var r = CycleLearner.learn(50, 10, 1); // < 0.3 * 50
        assertEquals(Outcome.TOO_EARLY, r.outcome());
        assertEquals(50, r.cycleDays());
    }

    @Test
    void tooLateIsIgnored() {
        var r = CycleLearner.learn(50, 200, 1); // > 3 * 50
        assertEquals(Outcome.TOO_LATE, r.outcome());
        assertEquals(50, r.cycleDays());
    }

    @Test
    void boundariesAreInclusive() {
        assertEquals(Outcome.ACCEPTED, CycleLearner.learn(50, 15, 1).outcome());
        assertEquals(Outcome.ACCEPTED, CycleLearner.learn(50, 150, 1).outcome());
    }
}
