package com.momoassistant.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.momoassistant.demo.DemoDayPlan.BillDue;
import com.momoassistant.demo.DemoDayPlan.Existing;
import com.momoassistant.demo.persona.DemoSpendingPattern;
import com.momoassistant.demo.persona.PersonaData;
import com.momoassistant.demo.persona.PersonaData.Money;
import com.momoassistant.transaction.domain.TransactionSource;
import com.momoassistant.transaction.domain.TransactionType;

class DemoDayPlanTest {

    private static final long SALARY = 15_000_000;
    private static final LocalDate DEC_2 = LocalDate.of(2026, 12, 2);

    private static PersonaData data;
    private static DemoSpendingPattern pattern;

    /** The account's transactions, standing in for the table. Starts as the sample data leaves it: nothing after 29/11. */
    private final List<Existing> store = new ArrayList<>();

    @BeforeAll
    static void load() {
        data = PersonaData.load();
        pattern = DemoSpendingPattern.from(data);
    }

    @BeforeEach
    void emptyStore() {
        store.clear();
    }

    private static List<BillDue> billsIn(YearMonth month) {
        return data.bills().stream()
                .map(b -> new BillDue(b.name(), b.categoryCode(), b.amount(),
                        month.atDay(Math.min(b.dayOfMonth(), month.lengthOfMonth()))))
                .toList();
    }

    private List<Money> plan(LocalDate day) {
        YearMonth month = YearMonth.from(day);
        List<Existing> rows = store.stream().filter(e -> YearMonth.from(e.date()).equals(month)).toList();
        return DemoDayPlan.missing(day, SALARY, billsIn(month), pattern, rows);
    }

    /** Same as the generator: ask what is missing, write it. */
    private int fill(LocalDate day) {
        List<Money> added = plan(day);
        added.forEach(m -> store.add(new Existing(m.date(), m.income() ? TransactionType.INCOME : TransactionType.EXPENSE,
                m.amount(), m.categoryCode(), m.description())));
        return added.size();
    }

    private int fillRange(LocalDate fromExclusive, LocalDate toInclusive) {
        int added = 0;
        for (LocalDate d = fromExclusive.plusDays(1); !d.isAfter(toInclusive); d = d.plusDays(1)) {
            added += fill(d);
        }
        return added;
    }

    private long sum(YearMonth month, TransactionType type) {
        return store.stream().filter(e -> e.type() == type && YearMonth.from(e.date()).equals(month)).mapToLong(Existing::amount).sum();
    }

    @Test
    void theFirstDayCatchesUpOnThePayAndTheGymOfTheFirstWhichTheSampleDataLacks() {
        List<Money> day = plan(LocalDate.of(2026, 12, 3));

        Money pay = day.stream().filter(Money::income).findFirst().orElseThrow();
        assertEquals(LocalDate.of(2026, 12, 1), pay.date());
        assertEquals(SALARY, pay.amount());
        assertEquals("Công ty TNHH Creative Media thanh toán lương tháng 11/2026", pay.description());

        Money gym = day.stream().filter(m -> m.categoryCode().equals("HEALTH")).findFirst().orElseThrow();
        assertEquals(LocalDate.of(2026, 12, 1), gym.date());
        assertEquals(TransactionSource.BILL, gym.source());
        assertEquals(400_000, gym.amount());

        // rent is due on the 5th: not yet
        assertTrue(day.stream().noneMatch(m -> m.categoryCode().equals("HOUSING")));
    }

    @Test
    void billsAreAddedOnTheirDueDateInTheirOwnMonth() {
        fillRange(DEC_2, LocalDate.of(2026, 12, 4));
        assertEquals(0, store.stream().filter(e -> e.categoryCode().equals("HOUSING")).count());

        fill(LocalDate.of(2026, 12, 5));
        Existing rent = store.stream().filter(e -> e.categoryCode().equals("HOUSING")).findFirst().orElseThrow();
        assertEquals(LocalDate.of(2026, 12, 5), rent.date());
        assertEquals(3_500_000, rent.amount());
        assertEquals("Thanh toán Tiền thuê nhà tháng 12/2026", rent.description());
    }

    @Test
    void aFilledDayAsksForNothingMore() {
        fillRange(DEC_2, LocalDate.of(2027, 1, 31));
        for (LocalDate d = DEC_2.plusDays(1); !d.isAfter(LocalDate.of(2027, 1, 31)); d = d.plusDays(1)) {
            assertEquals(List.of(), plan(d), d + " should already be filled");
        }
    }

    @Test
    void travellingTheSameRangeTwiceAddsNothingTheSecondTime() {
        int first = fillRange(DEC_2, LocalDate.of(2027, 1, 1));
        int rows = store.size();
        assertEquals(first, store.size());
        assertTrue(first > 25, "a month of pay, bills and everyday spending is dozens of rows, got " + first);

        assertEquals(0, fillRange(DEC_2, LocalDate.of(2027, 1, 1)));
        assertEquals(rows, store.size());
    }

    @Test
    void goingBackToTheStartAndTravellingAgainOverlapsWithoutDuplicates() {
        fillRange(DEC_2, LocalDate.of(2026, 12, 31)); // +30 from 2 Dec
        int rows = store.size();

        // "Về ngày gốc" keeps the data; then +7, +7, +30 all start at 2 Dec again
        assertEquals(0, fillRange(DEC_2, LocalDate.of(2026, 12, 9)));
        assertEquals(0, fillRange(DEC_2, LocalDate.of(2026, 12, 16)));
        // a longer trip adds only what is beyond what exists
        int beyond = fillRange(DEC_2, LocalDate.of(2027, 1, 15));
        assertTrue(beyond > 0);
        assertEquals(rows + beyond, store.size());
        assertEquals(0, fillRange(DEC_2, LocalDate.of(2027, 1, 15)));
    }

    @Test
    void oneDayThenAWeekThenAMonthEndsUpExactlyLikeOneTripOfTheSameLength() {
        List<Existing> inSteps;
        fillRange(DEC_2, DEC_2.plusDays(1));
        fillRange(DEC_2.plusDays(1), DEC_2.plusDays(8));
        fillRange(DEC_2.plusDays(8), DEC_2.plusDays(38));
        inSteps = List.copyOf(store);

        store.clear();
        fillRange(DEC_2, DEC_2.plusDays(38));
        assertEquals(sortedKeys(store), sortedKeys(inSteps));
    }

    private static List<String> sortedKeys(List<Existing> rows) {
        return rows.stream().map(e -> e.date() + "|" + e.type() + "|" + e.amount() + "|" + e.categoryCode() + "|" + e.description())
                .sorted().toList();
    }

    @Test
    void aMonthGetsOnePayAndAllItsBillsNoMatterHowManyDaysWereVisited() {
        fillRange(DEC_2, LocalDate.of(2026, 12, 31));
        YearMonth dec = YearMonth.of(2026, 12);
        assertEquals(SALARY, sum(dec, TransactionType.INCOME));
        assertEquals(4_650_000, store.stream()
                .filter(e -> e.type() == TransactionType.EXPENSE && List.of("HEALTH", "HOUSING", "BILLS").contains(e.categoryCode()))
                .mapToLong(Existing::amount).sum());
        assertEquals(1, store.stream().filter(e -> e.type() == TransactionType.INCOME).count());
    }

    @Test
    void theNextMonthsPayIsDatedOnItsFirstAndNamesTheMonthBefore() {
        fillRange(DEC_2, LocalDate.of(2027, 1, 1));
        Existing pay = store.stream().filter(e -> e.type() == TransactionType.INCOME && e.date().getYear() == 2027)
                .findFirst().orElseThrow();
        assertEquals(LocalDate.of(2027, 1, 1), pay.date());
        assertEquals("Công ty TNHH Creative Media thanh toán lương tháng 12/2026", pay.description());
    }

    @Test
    void closingDecemberFindsPayBillsAndLivingCostsSoTheMonthSavesRealMoney() {
        fillRange(DEC_2, LocalDate.of(2027, 1, 1));
        YearMonth dec = YearMonth.of(2026, 12);
        long saved = sum(dec, TransactionType.INCOME) - sum(dec, TransactionType.EXPENSE);
        // spec 6.6: actual = income − spending. Without generated data this was 0.
        assertTrue(saved > 5_000_000 && saved < 10_000_000, "December saved " + saved);
    }

    @Test
    void aPayEnteredByHandIsNotPaidTwice() {
        store.add(new Existing(DEC_2, TransactionType.INCOME, SALARY, "INCOME", "Lương tháng 12"));
        fillRange(DEC_2, LocalDate.of(2026, 12, 31));
        assertEquals(1, store.stream().filter(e -> e.type() == TransactionType.INCOME).count());
    }

    @Test
    void aSmallerIncomeDoesNotStandInForThePay() {
        store.add(new Existing(DEC_2, TransactionType.INCOME, 500_000, "INCOME", "Thưởng"));
        fillRange(DEC_2, LocalDate.of(2026, 12, 31));
        assertEquals(2, store.stream().filter(e -> e.type() == TransactionType.INCOME).count());
    }

    @Test
    void aBillAlreadyPaidBySomeOtherMeansIsNotPaidAgain() {
        // e.g. imported from a statement, worded differently and a day late
        store.add(new Existing(LocalDate.of(2026, 12, 6), TransactionType.EXPENSE, 3_500_000, "HOUSING",
                "Chuyển khoản tiền thuê nhà Quận 3 tháng 12/2026"));
        fillRange(DEC_2, LocalDate.of(2026, 12, 31));
        assertEquals(1, store.stream().filter(e -> e.categoryCode().equals("HOUSING")).count());
    }

    @Test
    void twoBillsOfTheSameKindAreEachSettledByTheirOwnExpense() {
        List<BillDue> twoPhones = List.of(
                new BillDue("Cước điện thoại A", "BILLS", 150_000, LocalDate.of(2026, 12, 3)),
                new BillDue("Cước điện thoại B", "BILLS", 150_000, LocalDate.of(2026, 12, 3)));
        List<Existing> oneExpense = List.of(new Existing(LocalDate.of(2026, 12, 3), TransactionType.EXPENSE, 150_000, "BILLS", "x"));

        List<Money> missing = DemoDayPlan.missing(LocalDate.of(2026, 12, 3), SALARY, twoPhones, pattern, oneExpense);
        assertEquals(1, missing.stream().filter(m -> m.categoryCode().equals("BILLS")).count());
    }

    @Test
    void anInactiveBillIsSimplyNotInTheListSoNothingIsAddedForIt() {
        List<Money> missing = DemoDayPlan.missing(LocalDate.of(2026, 12, 31), SALARY, List.of(), pattern, List.of());
        assertTrue(missing.stream().noneMatch(m -> m.source() == TransactionSource.BILL));
    }
}
