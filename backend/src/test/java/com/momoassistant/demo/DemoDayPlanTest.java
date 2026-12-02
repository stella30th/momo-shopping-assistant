package com.momoassistant.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.momoassistant.demo.DemoDayPlan.BillDue;
import com.momoassistant.demo.DemoDayPlan.Existing;
import com.momoassistant.demo.DemoDayPlan.Plan;
import com.momoassistant.demo.persona.DemoSpendingPattern;
import com.momoassistant.demo.persona.PersonaData;
import com.momoassistant.demo.persona.PersonaData.Money;
import com.momoassistant.transaction.domain.TransactionSource;
import com.momoassistant.transaction.domain.TransactionType;

class DemoDayPlanTest {

    private static final long SALARY = 15_000_000;
    private static final LocalDate DEC_2 = LocalDate.of(2026, 12, 2);
    private static final LocalDate NOV = LocalDate.of(2026, 11, 1);

    private static PersonaData data;
    private static DemoSpendingPattern pattern;

    /** A bill as the database holds it: what it asks, and the month it is settled up to. */
    private static final class Bill {
        final long id;
        String name;
        String categoryCode;
        long amount;
        int dayOfMonth;
        LocalDate settledMonth;

        Bill(long id, String name, String categoryCode, long amount, int dayOfMonth, LocalDate settledMonth) {
            this.id = id;
            this.name = name;
            this.categoryCode = categoryCode;
            this.amount = amount;
            this.dayOfMonth = dayOfMonth;
            this.settledMonth = settledMonth;
        }
    }

    /** The account's transactions and bills, standing in for the tables. */
    private final List<Existing> store = new ArrayList<>();
    private final List<Bill> bills = new ArrayList<>();

    @BeforeAll
    static void load() {
        data = PersonaData.load();
        pattern = DemoSpendingPattern.from(data);
    }

    /** The sample persona as the seeder leaves it: statement up to 29/11, bills settled up to November. */
    @BeforeEach
    void samplePersona() {
        store.clear();
        bills.clear();
        long id = 1;
        for (PersonaData.Bill b : data.bills()) {
            bills.add(new Bill(id++, b.name(), b.categoryCode(), b.amount(), b.dayOfMonth(), NOV));
        }
    }

    private List<BillDue> billsIn(YearMonth month) {
        return bills.stream()
                .map(b -> new BillDue(b.id, b.name, b.categoryCode, b.amount,
                        month.atDay(Math.min(b.dayOfMonth, month.lengthOfMonth())), b.settledMonth))
                .toList();
    }

    private Plan plan(LocalDate day) {
        YearMonth month = YearMonth.from(day);
        List<Existing> rows = store.stream().filter(e -> YearMonth.from(e.date()).equals(month)).toList();
        return DemoDayPlan.plan(day, SALARY, billsIn(month), pattern, rows);
    }

    /** Same as the generator: ask what is missing, write it, mark the bills. */
    private int fill(LocalDate day) {
        Plan p = plan(day);
        p.missing().forEach(m -> store.add(new Existing(m.date(), m.income() ? TransactionType.INCOME : TransactionType.EXPENSE,
                m.amount(), m.categoryCode(), m.description())));
        bills.stream().filter(b -> p.settledBills().contains(b.id)).forEach(b -> b.settledMonth = YearMonth.from(day).atDay(1));
        return p.missing().size();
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

    private List<Existing> rowsOf(String categoryCode) {
        return store.stream().filter(e -> e.categoryCode().equals(categoryCode)).toList();
    }

    private static List<String> sortedKeys(List<Existing> rows) {
        return rows.stream().map(e -> e.date() + "|" + e.type() + "|" + e.amount() + "|" + e.categoryCode() + "|" + e.description())
                .sorted().toList();
    }

    // ---------------------------------------------------------------- the normal demo: 02/12/2026 → 01/01/2027

    @Test
    void theDemoMonthFromTheSecondOfDecemberToTheFirstOfJanuaryIsExactlyWhatTheScriptsQuote() {
        int added = fillRange(DEC_2, LocalDate.of(2027, 1, 1));

        assertEquals(27, added);
        YearMonth dec = YearMonth.of(2026, 12);
        assertEquals(SALARY, sum(dec, TransactionType.INCOME));
        assertEquals(6_870_000, sum(dec, TransactionType.EXPENSE));
        // spec 6.6: actual saved = income − spending. DEMO_SCRIPT_3M quotes "khoảng 8,13 triệu" for December.
        assertEquals(8_130_000, sum(dec, TransactionType.INCOME) - sum(dec, TransactionType.EXPENSE));

        // all four bills of December, once each, on their due dates
        assertEquals(List.of(LocalDate.of(2026, 12, 1)), rowsOf("HEALTH").stream().map(Existing::date).filter(d -> d.getMonthValue() == 12).toList());
        assertEquals(LocalDate.of(2026, 12, 5), rowsOf("HOUSING").getFirst().date());
        assertEquals(4_650_000, store.stream()
                .filter(e -> YearMonth.from(e.date()).equals(dec) && List.of("HEALTH", "HOUSING", "BILLS").contains(e.categoryCode()))
                .mapToLong(Existing::amount).sum());

        // January: pay and gym of the 1st, nothing beyond
        assertEquals(1, store.stream().filter(e -> e.date().equals(LocalDate.of(2027, 1, 1)) && e.type() == TransactionType.INCOME).count());
        assertEquals(2, store.stream().filter(e -> e.date().getYear() == 2027).count());
    }

    @Test
    void theNormalDemoNeverCreatesAPurchaseOfTheCupboard() {
        fillRange(DEC_2, LocalDate.of(2027, 5, 31));
        List<String> cupboard = List.of("SKINCARE", "PERFUME", "SUPPLEMENT", "BEVERAGE", "HOUSEHOLD", "PERSONAL_CARE", "GROCERY");
        assertTrue(store.stream().noneMatch(e -> cupboard.contains(e.categoryCode())));
    }

    @Test
    void theFirstDayCatchesUpOnThePayAndTheGymOfTheFirstWhichTheSampleDataLacks() {
        List<Money> day = plan(LocalDate.of(2026, 12, 3)).missing();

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
        assertEquals(0, rowsOf("HOUSING").size());

        fill(LocalDate.of(2026, 12, 5));
        Existing rent = rowsOf("HOUSING").getFirst();
        assertEquals(LocalDate.of(2026, 12, 5), rent.date());
        assertEquals(3_500_000, rent.amount());
        assertEquals("Thanh toán Tiền thuê nhà tháng 12/2026", rent.description());
    }

    @Test
    void theNextMonthsPayIsDatedOnItsFirstAndNamesTheMonthBefore() {
        fillRange(DEC_2, LocalDate.of(2027, 1, 1));
        Existing pay = store.stream().filter(e -> e.type() == TransactionType.INCOME && e.date().getYear() == 2027)
                .findFirst().orElseThrow();
        assertEquals(LocalDate.of(2027, 1, 1), pay.date());
        assertEquals("Công ty TNHH Creative Media thanh toán lương tháng 12/2026", pay.description());
    }

    // ---------------------------------------------------------------- repeating a trip

    @Test
    void aFilledDayAsksForNothingMore() {
        fillRange(DEC_2, LocalDate.of(2027, 1, 31));
        for (LocalDate d = DEC_2.plusDays(1); !d.isAfter(LocalDate.of(2027, 1, 31)); d = d.plusDays(1)) {
            Plan p = plan(d);
            assertEquals(List.of(), p.missing(), d + " should already be filled");
            assertEquals(List.of(), p.settledBills(), d + " should have no bill left to settle");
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
        fillRange(DEC_2, DEC_2.plusDays(1));
        fillRange(DEC_2.plusDays(1), DEC_2.plusDays(8));
        fillRange(DEC_2.plusDays(8), DEC_2.plusDays(38));
        List<Existing> inSteps = List.copyOf(store);

        store.clear();
        bills.forEach(b -> b.settledMonth = NOV);
        fillRange(DEC_2, DEC_2.plusDays(38));
        assertEquals(sortedKeys(store), sortedKeys(inSteps));
    }

    // ---------------------------------------------------------------- bills added or edited

    @Test
    void aBillAddedAfterThisMonthsDueDateStartsWithTheNextDueDate() {
        // created on 20/12 with due day 3: BillService marks December as settled
        bills.add(new Bill(99, "Internet", "BILLS", 123_000, 3, LocalDate.of(2026, 12, 1)));

        fillRange(LocalDate.of(2026, 12, 20), LocalDate.of(2027, 1, 31));

        List<Existing> internet = store.stream().filter(e -> e.amount() == 123_000).toList();
        assertEquals(List.of(LocalDate.of(2027, 1, 3)), internet.stream().map(Existing::date).toList());
        assertEquals("Thanh toán Internet tháng 01/2027", internet.getFirst().description());
        // the already-existing bills of December are still recorded in their own period
        assertEquals(LocalDate.of(2026, 12, 10), rowsOf("BILLS").stream().filter(e -> e.amount() == 600_000).findFirst().orElseThrow().date());
    }

    @Test
    void aBillThatExistedBeforeItsDueDateIsRecordedOnThatDate() {
        // created on 20/12 with due day 25: December is not settled yet
        bills.add(new Bill(99, "Internet", "BILLS", 123_000, 25, LocalDate.of(2026, 11, 1)));

        fillRange(LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 31));

        List<Existing> internet = store.stream().filter(e -> e.amount() == 123_000).toList();
        assertEquals(List.of(LocalDate.of(2026, 12, 25)), internet.stream().map(Existing::date).toList());
    }

    @Test
    void aBillEditedAfterItWasPaidIsNotPaidAgainThisMonth() {
        fillRange(DEC_2, LocalDate.of(2026, 12, 6));
        assertEquals(1, rowsOf("HOUSING").size()); // rent of the 5th

        // the rent is raised and moved to the 20th: December's payment is already accounted for
        Bill rent = bills.stream().filter(b -> b.categoryCode.equals("HOUSING")).findFirst().orElseThrow();
        rent.amount = 3_800_000;
        rent.dayOfMonth = 20;
        fillRange(LocalDate.of(2026, 12, 6), LocalDate.of(2026, 12, 31));
        assertEquals(1, rowsOf("HOUSING").size());
        assertEquals(3_500_000, rowsOf("HOUSING").getFirst().amount());

        // from January the new terms apply
        fillRange(LocalDate.of(2026, 12, 31), LocalDate.of(2027, 1, 31));
        List<Existing> rentRows = rowsOf("HOUSING");
        assertEquals(2, rentRows.size());
        assertEquals(LocalDate.of(2027, 1, 20), rentRows.getLast().date());
        assertEquals(3_800_000, rentRows.getLast().amount());
    }

    @Test
    void aBillEditedBeforeItIsPaidIsRecordedOnceWithTheNewTerms() {
        fillRange(DEC_2, LocalDate.of(2026, 12, 3));
        Bill rent = bills.stream().filter(b -> b.categoryCode.equals("HOUSING")).findFirst().orElseThrow();
        rent.amount = 3_800_000;
        rent.dayOfMonth = 8;

        fillRange(LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 31));
        assertEquals(1, rowsOf("HOUSING").size());
        assertEquals(LocalDate.of(2026, 12, 8), rowsOf("HOUSING").getFirst().date());
        assertEquals(3_800_000, rowsOf("HOUSING").getFirst().amount());
    }

    @Test
    void aBillAlreadyPaidBySomeOtherMeansIsNotPaidAgainAndIsMarkedSettled() {
        // e.g. imported from a statement, worded differently and a day late
        store.add(new Existing(LocalDate.of(2026, 12, 6), TransactionType.EXPENSE, 3_500_000, "HOUSING",
                "Chuyển khoản tiền thuê nhà Quận 3 tháng 12/2026"));
        fillRange(DEC_2, LocalDate.of(2026, 12, 31));
        assertEquals(1, rowsOf("HOUSING").size());
        assertEquals(LocalDate.of(2026, 12, 1), bills.stream().filter(b -> b.categoryCode.equals("HOUSING")).findFirst().orElseThrow().settledMonth);
    }

    @Test
    void twoBillsOfTheSameKindAreEachSettledByTheirOwnExpense() {
        List<BillDue> twoPhones = List.of(
                new BillDue(1, "Cước điện thoại A", "BILLS", 150_000, LocalDate.of(2026, 12, 3), null),
                new BillDue(2, "Cước điện thoại B", "BILLS", 150_000, LocalDate.of(2026, 12, 3), null));
        List<Existing> oneExpense = List.of(new Existing(LocalDate.of(2026, 12, 3), TransactionType.EXPENSE, 150_000, "BILLS", "x"));

        Plan p = DemoDayPlan.plan(LocalDate.of(2026, 12, 3), SALARY, twoPhones, pattern, oneExpense);
        assertEquals(1, p.missing().stream().filter(m -> m.categoryCode().equals("BILLS")).count());
        assertEquals(List.of(1L, 2L), p.settledBills());
    }

    @Test
    void anInactiveBillIsSimplyNotInTheListSoNothingIsAddedForIt() {
        Plan p = DemoDayPlan.plan(LocalDate.of(2026, 12, 31), SALARY, List.of(), pattern, List.of());
        assertTrue(p.missing().stream().noneMatch(m -> m.source() == TransactionSource.BILL));
        assertEquals(List.of(), p.settledBills());
    }

    // ---------------------------------------------------------------- pay

    @Test
    void aMonthGetsOnePayNoMatterHowManyDaysWereVisited() {
        fillRange(DEC_2, LocalDate.of(2026, 12, 31));
        assertEquals(SALARY, sum(YearMonth.of(2026, 12), TransactionType.INCOME));
        assertEquals(1, store.stream().filter(e -> e.type() == TransactionType.INCOME).count());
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
}
