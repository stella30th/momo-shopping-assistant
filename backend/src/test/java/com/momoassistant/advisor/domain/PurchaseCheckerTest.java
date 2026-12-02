package com.momoassistant.advisor.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.momoassistant.advisor.domain.PurchaseChecker.GoalMonth;
import com.momoassistant.advisor.domain.PurchaseChecker.Input;
import com.momoassistant.advisor.domain.PurchaseChecker.StockFact;
import com.momoassistant.advisor.domain.PurchaseChecker.Verdict;

class PurchaseCheckerTest {

    private static final StockFact SUNSCREEN = new StockFact(1, "Kem chống nắng", 45, 20, LocalDate.of(2026, 12, 22));

    private static Input input(long price, StockFact stock, Long limit, long spent, long balance, long bills, GoalMonth g) {
        return new Input("Kem chống nắng", price, stock, limit, spent, balance, bills, g);
    }

    @Test
    void everythingFineIsOk() {
        var f = PurchaseChecker.check(input(450_000, null, null, 0, 10_000_000, 0, null));
        assertEquals(Verdict.OK, f.verdict());
        assertEquals(0, f.warningCount());
    }

    @Test
    void duplicateWarnsWhileMoreThan20PercentLeft() {
        assertTrue(PurchaseChecker.check(input(1, SUNSCREEN, null, 0, 1_000_000, 0, null)).duplicate().warn());
        var nearlyOut = new StockFact(1, "Kem chống nắng", 20, 5, LocalDate.of(2026, 12, 7));
        assertFalse(PurchaseChecker.check(input(1, nearlyOut, null, 0, 1_000_000, 0, null)).duplicate().warn());
    }

    @Test
    void budgetReportsHowMuchIsExceeded() {
        var f = PurchaseChecker.check(input(450_000, null, 1_500_000L, 1_300_000, 10_000_000, 0, null));
        assertTrue(f.budget().warn());
        assertEquals(250_000, f.budget().overBy());
        assertEquals(1_750_000, f.budget().spentAfter());
    }

    @Test
    void noBudgetNeverWarns() {
        assertFalse(PurchaseChecker.check(input(5_000_000, null, null, 0, 10_000_000, 0, null)).budget().warn());
    }

    @Test
    void liquidityWarnsWhenBalanceAfterIsBelowUpcomingBills() {
        var f = PurchaseChecker.check(input(450_000, null, null, 0, 3_800_000, 3_500_000, null));
        assertTrue(f.liquidity().warn());
        assertEquals(3_350_000, f.liquidity().balanceAfter());
        assertEquals(Verdict.AVOID, f.verdict());
    }

    @Test
    void goalDelayIsOverflowDividedByDailySaving() {
        // planned 3.000.000 / 30 = 100.000 per day; slack 200.000; price 450.000 → overflow 250.000 → 3 days
        var f = PurchaseChecker.check(input(450_000, null, null, 0, 10_000_000, 0, new GoalMonth("Du lịch", 3_000_000, 200_000)));
        assertTrue(f.goal().warn());
        assertEquals(250_000, f.goal().overflow());
        assertEquals(3L, f.goal().delayDays());
        assertEquals(Verdict.CAUTION, f.verdict());
    }

    @Test
    void goalWithinSlackHasNoDelay() {
        var f = PurchaseChecker.check(input(100_000, null, null, 0, 10_000_000, 0, new GoalMonth("Du lịch", 3_000_000, 200_000)));
        assertFalse(f.goal().warn());
        assertEquals(0L, f.goal().delayDays());
    }

    @Test
    void goalDelayUnknownWhenNothingIsPlannedThisMonth() {
        var f = PurchaseChecker.check(input(100_000, null, null, 0, 10_000_000, 0, new GoalMonth("Du lịch", 0, 0)));
        assertTrue(f.goal().warn());
        assertNull(f.goal().delayDays());
    }

    @Test
    void twoWarningsMeanAvoid() {
        var f = PurchaseChecker.check(input(450_000, SUNSCREEN, 300_000L, 0, 10_000_000, 0, null));
        assertEquals(2, f.warningCount());
        assertEquals(Verdict.AVOID, f.verdict());
    }

    @Test
    void similarNames() {
        assertTrue(PurchaseChecker.similar("kem chong nang la roche posay", "kem chong nang"));
        assertTrue(PurchaseChecker.similar("sua rua mat cerave 236ml", "sua rua mat cerave"));
        assertFalse(PurchaseChecker.similar("dau goi head shoulders", "nuoc giat omo"));
        assertFalse(PurchaseChecker.similar("", "kem"));
    }
}
