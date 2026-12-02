package com.momoassistant.demo.persona;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.momoassistant.demo.persona.PersonaData.Money;
import com.momoassistant.transaction.domain.TransactionSource;

class DemoSpendingPatternTest {

    private static PersonaData data;
    private static DemoSpendingPattern pattern;

    @BeforeAll
    static void load() {
        data = PersonaData.load();
        pattern = DemoSpendingPattern.from(data);
    }

    private static long total(YearMonth month) {
        long sum = 0;
        for (LocalDate d = month.atDay(1); !d.isAfter(month.atEndOfMonth()); d = d.plusDays(1)) {
            sum += pattern.livingOn(d).stream().mapToLong(Money::amount).sum();
        }
        return sum;
    }

    /** What the sample statement and shopping history say Linh spent in a month, bills and cupboard items aside. */
    private static long spentInSample(YearMonth month) {
        long everyday = data.money().stream()
                .filter(m -> !m.income() && m.source() != TransactionSource.BILL && YearMonth.from(m.date()).equals(month))
                .mapToLong(Money::amount).sum();
        long clothes = data.purchases().stream()
                .filter(p -> p.inStatement() && p.categoryCode().equals("SHOPPING") && YearMonth.from(p.date()).equals(month))
                .mapToLong(p -> p.unitPrice() * p.quantity()).sum();
        return everyday + clothes;
    }

    @Test
    void everySimulatedMonthSpendsWhatOneOfTheSampleMonthsSpent() {
        List<Long> sampleTotals = DemoSpendingPattern.SOURCE_MONTHS.stream().map(DemoSpendingPatternTest::spentInSample).toList();
        // Dec 2026 – May 2027 covers 28-, 30- and 31-day months: folding the missing days must not lose or add money.
        for (YearMonth m = YearMonth.of(2026, 12); !m.isAfter(YearMonth.of(2027, 5)); m = m.plusMonths(1)) {
            assertTrue(sampleTotals.contains(total(m)), m + " spends " + total(m) + ", sample months spent " + sampleTotals);
        }
    }

    @Test
    void aMonthIsReplayedFromTheSampleInRotation() {
        List<Long> totals = java.util.stream.Stream.iterate(YearMonth.of(2026, 12), m -> m.plusMonths(1)).limit(3)
                .map(DemoSpendingPatternTest::total).toList();
        assertEquals(3, Set.copyOf(totals).size(), "three consecutive months should replay three different sample months");
        assertEquals(total(YearMonth.of(2026, 12)), total(YearMonth.of(2027, 3)));
    }

    @Test
    void ordinaryMonthsLandNearLinhsLivingCostOfAboutTwoPointSixMillion() {
        for (YearMonth m = YearMonth.of(2026, 12); !m.isAfter(YearMonth.of(2027, 5)); m = m.plusMonths(1)) {
            long t = total(m);
            assertTrue(t > 1_500_000 && t < 4_000_000, m + " living cost " + t);
        }
    }

    @Test
    void neverIncludesIncomeBillsOrAnythingThatNeedsProductDetails() {
        Set<String> allowed = Set.of("FOOD", "SNACK", "TRANSPORT", "ENTERTAINMENT", "SHOPPING");
        for (YearMonth month : DemoSpendingPattern.SOURCE_MONTHS) {
            for (LocalDate d = month.atDay(1); !d.isAfter(month.atEndOfMonth()); d = d.plusDays(1)) {
                for (Money m : pattern.livingOn(d)) {
                    assertFalse(m.income());
                    assertTrue(allowed.contains(m.categoryCode()), m.categoryCode() + ": " + m.description());
                    assertEquals(TransactionSource.MANUAL, m.source());
                    assertEquals(d, m.date());
                    assertTrue(m.amount() > 0);
                }
            }
        }
    }

    @Test
    void clothesAreKeptAsPlainSpendingNamedAfterTheShopOnly() {
        List<Money> shopping = DemoSpendingPattern.SOURCE_MONTHS.stream()
                .flatMap(month -> month.atDay(1).datesUntil(month.plusMonths(1).atDay(1)))
                .flatMap(d -> pattern.livingOn(d).stream())
                .filter(m -> m.categoryCode().equals("SHOPPING"))
                .toList();
        assertFalse(shopping.isEmpty());
        assertTrue(shopping.stream().allMatch(m -> m.description().startsWith("Mua sắm online · ")));
    }

    @Test
    void descriptionsDoNotCarryTheDateOfTheOriginalPayment() {
        for (YearMonth month : DemoSpendingPattern.SOURCE_MONTHS) {
            for (LocalDate d = month.atDay(1); !d.isAfter(month.atEndOfMonth()); d = d.plusDays(1)) {
                for (Money m : pattern.livingOn(d)) {
                    assertFalse(m.description().matches(".*\\d+/\\d+.*"), m.description());
                    assertFalse(m.description().matches("(?i).*(thứ |cuối tuần|Trung Thu|Halloween).*"), m.description());
                    assertEquals(m.description().trim(), m.description());
                }
            }
        }
        assertEquals("Trà sữa Phúc Long", DemoSpendingPattern.clean("Trà sữa Phúc Long chiều thứ Tư"));
        assertEquals("Highlands Coffee & bánh phô mai", DemoSpendingPattern.clean("Highlands Coffee & bánh phô mai nghỉ lễ 2/9"));
        assertEquals("Góp tiền bánh kem & trà sữa", DemoSpendingPattern.clean("Góp tiền bánh kem & trà sữa liên hoan 20/10"));
    }

    @Test
    void sameDayAlwaysGivesTheSameRows() {
        LocalDate day = LocalDate.of(2026, 12, 12);
        assertEquals(pattern.livingOn(day), pattern.livingOn(day));
    }
}
