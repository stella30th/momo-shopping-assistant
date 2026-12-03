package com.momoassistant.demo;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.momoassistant.bill.domain.RecurringBill;
import com.momoassistant.bill.service.BillService;
import com.momoassistant.category.service.CategoryService;
import com.momoassistant.demo.DemoDayPlan.BillDue;
import com.momoassistant.demo.DemoDayPlan.Existing;
import com.momoassistant.demo.DemoDayPlan.Plan;
import com.momoassistant.demo.persona.DemoSpendingPattern;
import com.momoassistant.demo.persona.PersonaData;
import com.momoassistant.demo.persona.PersonaData.Money;
import com.momoassistant.transaction.domain.TransactionType;
import com.momoassistant.transaction.repository.TransactionRepository;
import com.momoassistant.transaction.service.TransactionService;
import com.momoassistant.user.domain.User;

import lombok.RequiredArgsConstructor;

/**
 * Fills the days the demo clock skips with the income, bills and everyday spending the savings plan feeds on.
 * Demo account only, and safe to call again for the same day (see {@link DemoDayPlan}).
 * Runs inside the transaction of the day being processed, so a day's data and its daily job commit together.
 */
@Service
@RequiredArgsConstructor
public class DemoDayGenerator {

    /** Parsed once, on the first demo trip. */
    private record Profile(DemoSpendingPattern pattern, long salary) {}

    private final TransactionRepository stored;
    private final TransactionService transactions;
    private final CategoryService categories;
    private final BillService bills;

    private volatile Profile profile;

    /** @return number of transactions added; 0 for any account that is not the demo account */
    @Transactional
    public int generate(User user, LocalDate day) {
        if (!user.isDemo()) {
            return 0;
        }
        long userId = user.getId();
        YearMonth month = YearMonth.from(day);
        Profile p = profile();

        List<Existing> existing = stored
                .findByUserIdAndOccurredOnBetweenOrderByOccurredOnDescIdDesc(userId, month.atDay(1), month.atEndOfMonth())
                .stream()
                .map(t -> new Existing(t.getOccurredOn(), t.getType(), t.getAmount(), t.getCategory().getCode(), t.getDescription()))
                .toList();
        List<RecurringBill> active = bills.active(userId);
        List<BillDue> due = active.stream()
                .map(b -> new BillDue(b.getId(), b.getName(), b.getCategory().getCode(), b.getAmount(),
                        BillService.dueDateIn(b, month), b.getLastSettledMonth()))
                .toList();

        Plan plan = DemoDayPlan.plan(day, p.salary(), due, p.pattern(), existing);
        for (Money m : plan.missing()) {
            transactions.record(userId, m.income() ? TransactionType.INCOME : TransactionType.EXPENSE, m.amount(), m.date(),
                    categories.getByCode(m.categoryCode()), m.description(), m.source(), null);
        }
        // Same transaction as the rows above: a bill is marked paid for the month exactly when its payment exists.
        active.stream().filter(b -> plan.settledBills().contains(b.getId()))
                .forEach(b -> b.setLastSettledMonth(month.atDay(1)));
        return plan.missing().size();
    }

    private Profile profile() {
        Profile p = profile;
        if (p == null) {
            PersonaData data = PersonaData.load();
            long salary = data.money().stream().filter(Money::income).mapToLong(Money::amount).max()
                    .orElseThrow(() -> new IllegalStateException("The sample data has no salary"));
            p = profile = new Profile(DemoSpendingPattern.from(data), salary);
        }
        return p;
    }
}
