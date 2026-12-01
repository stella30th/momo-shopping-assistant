package com.momoassistant.savings.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.momoassistant.savings.domain.ReorderForecast.Reorder;
import com.momoassistant.savings.domain.ReorderForecast.Stock;
import com.momoassistant.savings.domain.SavingsAllocator.MonthInput;
import com.momoassistant.savings.domain.SavingsAllocator.MonthPlan;
import com.momoassistant.savings.domain.SavingsAllocator.Plan;

/** Demo persona from spec §9: 30M in 6 months (12/2026 → 05/2027), February 2027 is the heavy month. */
class SavingsPlanAlgorithmTest {

    private static final YearMonth DEC = YearMonth.of(2026, 12);
    private static final YearMonth MAY = YearMonth.of(2027, 5);
    private static final YearMonth FEB = YearMonth.of(2027, 2);

    private static final List<Stock> CUPBOARD = List.of(
            new Stock(1, "Nước hoa 100ml", LocalDate.of(2027, 2, 10), 150, 2_400_000),
            new Stock(2, "Serum", LocalDate.of(2027, 2, 5), 75, 900_000),
            new Stock(3, "Kem chống nắng", LocalDate.of(2026, 12, 30), 45, 450_000),
            new Stock(4, "Vitamin tổng hợp", LocalDate.of(2027, 2, 15), 60, 350_000),
            new Stock(5, "Dầu gội 650ml", LocalDate.of(2026, 12, 20), 50, 180_000),
            new Stock(6, "Sữa rửa mặt", LocalDate.of(2027, 1, 10), 60, 250_000),
            new Stock(7, "Nước giặt 3.6kg", LocalDate.of(2026, 12, 8), 35, 300_000),
            new Stock(8, "Cà phê hạt", LocalDate.of(2026, 12, 3), 20, 200_000));

    private static List<MonthInput> inputs(Map<YearMonth, List<Reorder>> reorders) {
        List<MonthInput> in = new ArrayList<>();
        reorders.forEach((m, list) -> in.add(new MonthInput(m, 15_000_000, 4_650_000, 2_500_000, ReorderForecast.total(list))));
        return in;
    }

    @Test
    void februaryIsTheHeavyMonthAndSavesLeast() {
        var reorders = ReorderForecast.forecast(CUPBOARD, DEC.atDay(1), DEC, MAY);
        assertEquals(6, reorders.size());
        assertTrue(reorders.get(FEB).stream().anyMatch(r -> r.name().startsWith("Nước hoa")));

        Plan plan = SavingsAllocator.allocate(inputs(reorders), 30_000_000);

        assertTrue(plan.feasible());
        assertEquals(30_000_000, plan.plannedTotal());
        MonthPlan feb = plan.months().stream().filter(m -> m.input().month().equals(FEB)).findFirst().orElseThrow();
        for (MonthPlan m : plan.months()) {
            if (m != feb) {
                assertTrue(m.planned() > feb.planned(), m.input().month() + " should save more than February");
            }
            assertTrue(m.planned() <= m.capacity() + SavingsAllocator.ROUND_TO * plan.months().size());
        }
    }

    @Test
    void everyMonthKeepsTheSameSlack() {
        var in = List.of(
                new MonthInput(DEC, 10_000_000, 0, 0, 1_500_000),
                new MonthInput(DEC.plusMonths(1), 10_000_000, 0, 0, 500_000),
                new MonthInput(DEC.plusMonths(2), 10_000_000, 0, 0, 0));
        // capacities 8.0M, 9.0M, 9.5M (after 5% buffer) → λ = (26.5 − 24) / 3
        Plan plan = SavingsAllocator.allocate(in, 24_000_000);
        assertEquals(24_000_000, plan.plannedTotal());
        long slack0 = plan.months().get(0).capacity() - plan.months().get(0).planned();
        long slack1 = plan.months().get(1).capacity() - plan.months().get(1).planned();
        assertTrue(Math.abs(slack0 - slack1) < SavingsAllocator.ROUND_TO);
        assertEquals(0, plan.months().get(0).planned() % SavingsAllocator.ROUND_TO);
    }

    @Test
    void monthThatCannotAffordTheSlackSavesNothing() {
        var in = List.of(
                new MonthInput(DEC, 10_000_000, 0, 0, 9_300_000),   // capacity 200k
                new MonthInput(DEC.plusMonths(1), 10_000_000, 0, 0, 0),
                new MonthInput(DEC.plusMonths(2), 10_000_000, 0, 0, 0));
        Plan plan = SavingsAllocator.allocate(in, 17_000_000);
        assertEquals(0, plan.months().get(0).planned());
        assertEquals(17_000_000, plan.plannedTotal());
    }

    @Test
    void unreachableGoalReportsShortfallAndMonthsNeeded() {
        var in = List.of(new MonthInput(DEC, 10_000_000, 5_000_000, 3_000_000, 0),
                new MonthInput(DEC.plusMonths(1), 10_000_000, 5_000_000, 3_000_000, 0));
        // capacity 1.5M each
        Plan plan = SavingsAllocator.allocate(in, 6_000_000);
        assertFalse(plan.feasible());
        assertEquals(3_000_000, plan.shortfall());
        assertNotNull(plan.minMonths());
        assertEquals(4, plan.minMonths());
        assertEquals(3_000_000, plan.plannedTotal());
    }

    @Test
    void overdueStockIsBoughtToday() {
        var stock = List.of(new Stock(1, "X", LocalDate.of(2026, 10, 1), 40, 100_000));
        var r = ReorderForecast.forecast(stock, LocalDate.of(2026, 12, 3), DEC, DEC.plusMonths(1));
        assertEquals(LocalDate.of(2026, 12, 3), r.get(DEC).get(0).on());
        assertEquals(LocalDate.of(2027, 1, 12), r.get(DEC.plusMonths(1)).get(0).on());
    }

    @Test
    void overdueStockIsNotCountedAgainWhenTheWindowStartsLater() {
        // Rebalance on 02/01 with January kept as is: the overdue item is bought in January, next time in February.
        var stock = List.of(new Stock(1, "X", LocalDate.of(2026, 12, 18), 20, 200_000));
        YearMonth feb = YearMonth.of(2027, 2);
        var r = ReorderForecast.forecast(stock, LocalDate.of(2027, 1, 2), feb, feb);
        assertEquals(1, r.get(feb).size());
        assertEquals(LocalDate.of(2027, 2, 11), r.get(feb).get(0).on());
    }
}
