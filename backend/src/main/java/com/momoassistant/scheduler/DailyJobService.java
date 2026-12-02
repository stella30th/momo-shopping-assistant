package com.momoassistant.scheduler;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.momoassistant.bill.service.BillService;
import com.momoassistant.budget.service.BudgetService;
import com.momoassistant.inventory.domain.InventoryItem;
import com.momoassistant.inventory.domain.ItemStatus;
import com.momoassistant.inventory.repository.InventoryItemRepository;
import com.momoassistant.notification.service.NotificationService;
import com.momoassistant.scheduler.DailyRules.BillFacts;
import com.momoassistant.scheduler.DailyRules.BudgetFacts;
import com.momoassistant.scheduler.DailyRules.ItemFacts;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Runs the daily job (spec 6.3) for one user on one app date. Idempotent: replaying a day adds nothing. */
@Slf4j
@Service
@RequiredArgsConstructor
public class DailyJobService {

    private final InventoryItemRepository items;
    private final BillService bills;
    private final BudgetService budgets;
    private final NotificationService notifications;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate tx;

    /**
     * Published after each processed day. Modules that act on calendar milestones
     * (e.g. savings closing the previous month on day 1, spec 6.6) listen to this.
     */
    public record DayProcessedEvent(long userId, LocalDate day) {}

    /** @return number of new notifications */
    @Transactional
    public int runDay(long userId, LocalDate day) {
        List<InventoryItem> active = items.findByUserIdAndStatusOrderByPredictedRunoutOnAsc(userId, ItemStatus.ACTIVE);
        YearMonth month = YearMonth.from(day);

        var outcome = DailyRules.evaluate(day,
                active.stream().map(i -> new ItemFacts(i.getId(), i.getProduct().getName(), i.getPurchasedOn(),
                        i.getPredictedRunoutOn(), i.getExpiryDate())).toList(),
                bills.active(userId).stream().map(b -> new BillFacts(b.getId(), b.getName(), b.getAmount(),
                        BillService.nextDue(b, day))).toList(),
                budgets.statuses(userId, month).stream().map(s -> new BudgetFacts(s.budget().getId(),
                        s.budget().getCategory().getName(), month, s.budget().getLimitAmount(), s.spent())).toList());

        Set<Long> expired = new HashSet<>(outcome.expiredItemIds());
        active.stream().filter(i -> expired.contains(i.getId())).forEach(i -> i.close(ItemStatus.EXPIRED, day));

        int created = 0;
        for (var draft : outcome.drafts()) {
            if (notifications.raise(userId, day, draft)) {
                created++;
            }
        }
        events.publishEvent(new DayProcessedEvent(userId, day));
        log.debug("Daily job user={} day={} new notifications={}", userId, day, created);
        return created;
    }

    /**
     * Runs every day in {@code (from, to]} in order — used by time travel. Each day commits on its own.
     * Self-invocation bypasses the @Transactional proxy, hence the explicit template.
     *
     * @param beforeEachDay called with the day, inside that day's transaction, before its job runs: whatever
     *                      the day should contain (the demo account's generated spending) is then seen by the job
     */
    public int runRange(long userId, LocalDate fromExclusive, LocalDate toInclusive, Consumer<LocalDate> beforeEachDay) {
        int created = 0;
        for (LocalDate d = fromExclusive.plusDays(1); !d.isAfter(toInclusive); d = d.plusDays(1)) {
            LocalDate day = d;
            created += tx.execute(s -> {
                beforeEachDay.accept(day);
                return runDay(userId, day);
            });
        }
        return created;
    }
}
