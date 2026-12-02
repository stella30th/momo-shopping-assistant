package com.momoassistant.bill.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.momoassistant.bill.domain.RecurringBill;
import com.momoassistant.bill.dto.BillDtos.BillRequest;
import com.momoassistant.bill.repository.RecurringBillRepository;
import com.momoassistant.category.domain.Category;
import com.momoassistant.category.service.CategoryService;
import com.momoassistant.common.time.AppClock;

/** The settled month decides which due dates the demo time travel may record (see DemoDayPlan). */
class BillServiceTest {

    private static final LocalDate NOV = LocalDate.of(2026, 11, 1);
    private static final LocalDate DEC = LocalDate.of(2026, 12, 1);

    private RecurringBillRepository repo;
    private AppClock clock;
    private BillService service;

    @BeforeEach
    void setUp() {
        repo = mock(RecurringBillRepository.class);
        clock = mock(AppClock.class);
        CategoryService categories = mock(CategoryService.class);
        when(categories.getByCode(any())).thenReturn(mock(Category.class));
        when(repo.save(any(RecurringBill.class))).thenAnswer(i -> i.getArgument(0));
        service = new BillService(repo, categories, clock);
    }

    private void today(int y, int m, int d) {
        when(clock.today(anyLong())).thenReturn(LocalDate.of(y, m, d));
    }

    private static BillRequest request(int day, long amount, Boolean active) {
        return new BillRequest("Internet", amount, day, "BILLS", active);
    }

    private RecurringBill existing(int day, LocalDate settled, boolean active) {
        RecurringBill b = service.create(1, request(day, 100_000, active), YearMonth.from(settled).plusMonths(1));
        when(repo.findByIdAndUserId(anyLong(), anyLong())).thenReturn(Optional.of(b));
        return b;
    }

    @Test
    void aBillCreatedAfterThisMonthsDueDateStartsNextMonth() {
        today(2026, 12, 20);
        assertEquals(DEC, service.create(1, request(3, 100_000, null)).getLastSettledMonth());
    }

    @Test
    void aBillCreatedBeforeItsDueDateStartsThisMonth() {
        today(2026, 12, 2);
        assertEquals(NOV, service.create(1, request(5, 100_000, null)).getLastSettledMonth());
    }

    @Test
    void aBillCreatedOnItsDueDayStartsThisMonth() {
        today(2026, 12, 5);
        assertEquals(NOV, service.create(1, request(5, 100_000, null)).getLastSettledMonth());
    }

    @Test
    void aDueDayBeyondTheEndOfTheMonthFallsBackToTheLastDay() {
        today(2027, 2, 27);
        assertEquals(LocalDate.of(2027, 1, 1), service.create(1, request(31, 100_000, null)).getLastSettledMonth());
        today(2027, 2, 28);
        assertEquals(LocalDate.of(2027, 1, 1), service.create(1, request(31, 100_000, null)).getLastSettledMonth());
    }

    @Test
    void theSampleBillsStartWithThisMonthEvenThoughTheirDueDateIsBehindTheStartingDate() {
        today(2026, 12, 2);
        RecurringBill gym = service.create(1, request(1, 400_000, null), YearMonth.of(2026, 12));
        assertEquals(NOV, gym.getLastSettledMonth());
    }

    @Test
    void changingTheAmountOrNameNeverTouchesTheSettledMonth() {
        today(2026, 12, 20);
        RecurringBill b = existing(5, DEC, true); // December already accounted for
        service.update(1, 1, request(5, 999_000, true));
        assertEquals(DEC, b.getLastSettledMonth());

        RecurringBill unpaid = existing(5, NOV, true); // December not yet recorded, due date behind today
        service.update(1, 1, request(5, 999_000, true));
        assertEquals(NOV, unpaid.getLastSettledMonth()); // still to be recorded, with the new amount
    }

    @Test
    void movingAnUnpaidBillToADayThatHasPassedSkipsThisMonth() {
        today(2026, 12, 20);
        RecurringBill b = existing(25, NOV, true);
        service.update(1, 1, request(3, 100_000, true));
        assertEquals(DEC, b.getLastSettledMonth());
    }

    @Test
    void movingAnUnpaidBillToADayStillAheadKeepsThisMonth() {
        today(2026, 12, 20);
        RecurringBill b = existing(3, DEC, true);
        b.setLastSettledMonth(NOV); // not recorded
        service.update(1, 1, request(28, 100_000, true));
        assertEquals(NOV, b.getLastSettledMonth());
    }

    @Test
    void movingAPaidBillEarlierDoesNotBringBackThePayment() {
        today(2026, 12, 20);
        RecurringBill b = existing(25, DEC, true);
        service.update(1, 1, request(3, 100_000, true));
        assertEquals(DEC, b.getLastSettledMonth());
    }

    @Test
    void switchingABillBackOnAfterItsDueDateSkipsThisMonth() {
        today(2026, 12, 20);
        RecurringBill b = existing(3, NOV, false);
        service.update(1, 1, request(3, 100_000, true));
        assertEquals(DEC, b.getLastSettledMonth());
    }

    @Test
    void switchingABillOffLeavesItsSettledMonthAlone() {
        today(2026, 12, 20);
        RecurringBill b = existing(3, NOV, true);
        service.update(1, 1, request(3, 100_000, false));
        assertEquals(NOV, b.getLastSettledMonth());
    }
}
