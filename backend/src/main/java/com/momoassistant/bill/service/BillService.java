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
import com.momoassistant.common.web.NotFoundException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BillService {

    private final RecurringBillRepository bills;
    private final CategoryService categories;

    @Transactional(readOnly = true)
    public List<RecurringBill> list(long userId) {
        return bills.findByUserIdOrderByDayOfMonthAsc(userId);
    }

    @Transactional(readOnly = true)
    public List<RecurringBill> active(long userId) {
        return bills.findByUserIdAndActiveTrue(userId);
    }

    @Transactional
    public RecurringBill create(long userId, BillRequest req) {
        RecurringBill b = new RecurringBill(userId);
        apply(b, req);
        return bills.save(b);
    }

    @Transactional
    public RecurringBill update(long userId, long id, BillRequest req) {
        RecurringBill b = get(userId, id);
        apply(b, req);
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
