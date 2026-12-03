package com.momoassistant.bill.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.momoassistant.bill.domain.RecurringBill;
import com.momoassistant.bill.dto.BillDtos.BillRequest;
import com.momoassistant.bill.repository.RecurringBillRepository;
import com.momoassistant.category.service.CategoryService;
import com.momoassistant.common.time.AppClock;
import com.momoassistant.common.web.NotFoundException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BillService {

    private final RecurringBillRepository bills;
    private final CategoryService categories;
    private final AppClock clock;

    @Transactional(readOnly = true)
    public List<RecurringBill> list(long userId) {
        return bills.findByUserIdOrderByDayOfMonthAsc(userId);
    }

    @Transactional(readOnly = true)
    public List<RecurringBill> active(long userId) {
        return bills.findByUserIdAndActiveTrue(userId);
    }

    /** A new bill starts with the first due date that is not already behind today. */
    @Transactional
    public RecurringBill create(long userId, BillRequest req) {
        LocalDate today = clock.today(userId);
        RecurringBill b = new RecurringBill(userId);
        apply(b, req);
        b.setLastSettledMonth(YearMonth.from(today).minusMonths(1).atDay(1));
        skipDueDateAlreadyPassed(b, today);
        return bills.save(b);
    }

    /**
     * For a bill that existed before {@code firstUnsettled} (the sample persona's, whose statement ends the month
     * before): every month from then on is still to record, even when this month's due date is behind today.
     */
    @Transactional
    public RecurringBill create(long userId, BillRequest req, YearMonth firstUnsettled) {
        RecurringBill b = new RecurringBill(userId);
        apply(b, req);
        b.setLastSettledMonth(firstUnsettled.minusMonths(1).atDay(1));
        return bills.save(b);
    }

    /**
     * Editing never makes a payment that was already accounted for come back (the settled month stays). It only
     * stops a due date that is now behind today from being recorded after the fact: moving the bill to an earlier
     * day, or switching it back on.
     */
    @Transactional
    public RecurringBill update(long userId, long id, BillRequest req) {
        RecurringBill b = get(userId, id);
        boolean wasActive = b.isActive();
        short oldDay = b.getDayOfMonth();
        apply(b, req);
        if (b.isActive() && (!wasActive || b.getDayOfMonth() != oldDay)) {
            skipDueDateAlreadyPassed(b, clock.today(userId));
        }
        return b;
    }

    @Transactional
    public void delete(long userId, long id) {
        bills.delete(get(userId, id));
    }

    /** Due date in a given month; day 31 falls back to the month's last day. */
    public static LocalDate dueDateIn(RecurringBill b, YearMonth month) {
        return month.atDay(Math.min(b.getDayOfMonth(), month.lengthOfMonth()));
    }

    /** Next due date on or after {@code today}. */
    public static LocalDate nextDue(RecurringBill b, LocalDate today) {
        YearMonth m = YearMonth.from(today);
        LocalDate due = dueDateIn(b, m);
        return due.isBefore(today) ? dueDateIn(b, m.plusMonths(1)) : due;
    }

    /** This month's due date is behind {@code today} and not accounted for: leave it, the bill starts next month. */
    private static void skipDueDateAlreadyPassed(RecurringBill b, LocalDate today) {
        LocalDate thisMonth = YearMonth.from(today).atDay(1);
        boolean unsettled = b.getLastSettledMonth() == null || b.getLastSettledMonth().isBefore(thisMonth);
        if (unsettled && dueDateIn(b, YearMonth.from(today)).isBefore(today)) {
            b.setLastSettledMonth(thisMonth);
        }
    }

    private RecurringBill get(long userId, long id) {
        return bills.findByIdAndUserId(id, userId).orElseThrow(() -> new NotFoundException("Không tìm thấy khoản cố định"));
    }

    private void apply(RecurringBill b, BillRequest req) {
        b.setName(req.name());
        b.setAmount(req.amount());
        b.setDayOfMonth((short) req.dayOfMonth());
        b.setCategory(categories.getByCode(req.categoryCode()));
        b.setActive(req.active() == null || req.active());
    }
}
