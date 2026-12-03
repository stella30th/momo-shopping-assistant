package com.momoassistant.dashboard;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.momoassistant.bill.service.BillService;
import com.momoassistant.common.time.AppClock;
import com.momoassistant.dashboard.DashboardDtos.DashboardDto;
import com.momoassistant.dashboard.DashboardDtos.DueBill;
import com.momoassistant.dashboard.DashboardDtos.GoalProgress;
import com.momoassistant.dashboard.DashboardDtos.LastMonthProgress;
import com.momoassistant.dashboard.DashboardDtos.SoonItem;
import com.momoassistant.dashboard.DashboardDtos.SoonKind;
import com.momoassistant.inventory.domain.InventoryItem;
import com.momoassistant.inventory.service.InventoryService;
import com.momoassistant.notification.dto.NotificationDtos.NotificationDto;
import com.momoassistant.notification.service.NotificationService;
import com.momoassistant.savings.domain.SavingsGoal;
import com.momoassistant.savings.dto.SavingsDtos.MonthDto;
import com.momoassistant.savings.dto.SavingsDtos.PlanDto;
import com.momoassistant.savings.service.SavingsPlanService;
import com.momoassistant.transaction.dto.TransactionDtos.MonthSummary;
import com.momoassistant.transaction.dto.TransactionDtos.MonthTotals;
import com.momoassistant.transaction.service.TransactionService;

import lombok.RequiredArgsConstructor;

/** Spec S2: everything the home screen shows, in one call. */
@Service
@RequiredArgsConstructor
public class DashboardService {

    /** "Sắp hết / sắp hết hạn trong 7 ngày", "khoản sắp phải trả trong 7 ngày". */
    static final int WINDOW_DAYS = 7;
    static final int LATEST_NOTIFICATIONS = 3;

    private final AppClock clock;
    private final TransactionService transactions;
    private final InventoryService inventory;
    private final BillService bills;
    private final SavingsPlanService savings;
    private final NotificationService notifications;

    @Transactional(readOnly = true)
    public DashboardDto get(long userId) {
        LocalDate today = clock.today(userId);
        MonthSummary summary = transactions.summary(userId, YearMonth.from(today));

        return new DashboardDto(summary.balance(), summary.income(), summary.expense(),
                goal(userId, today), itemsSoon(userId, today), billsDue(userId, today),
                notifications.list(userId, LATEST_NOTIFICATIONS).stream().map(NotificationDto::of).toList(),
                notifications.unreadCount(userId));
    }

    private GoalProgress goal(long userId, LocalDate today) {
        YearMonth month = YearMonth.from(today);
        YearMonth prev = month.minusMonths(1);
        return savings.list(userId).stream()
                .filter(g -> g.status() == SavingsGoal.Status.ACTIVE)
                .findFirst()
                .map(g -> {
                    PlanDto plan = savings.plan(userId, g.id(), null);
                    long planned = plan.months().stream().filter(m -> YearMonth.from(m.month()).equals(month))
                            .mapToLong(MonthDto::planned).findFirst().orElse(0);
                    LastMonthProgress lastMonth = lastMonth(userId, prev, plan);
                    return new GoalProgress(g.id(), g.name(), g.targetAmount(), plan.savedSoFar(), month.atDay(1),
                            planned, lastMonth, plan.version(), plan.feasible());
                })
                .orElse(null);
    }

    private LastMonthProgress lastMonth(long userId, YearMonth prev, PlanDto plan) {
        var inPlan = plan.months().stream()
                .filter(m -> YearMonth.from(m.month()).equals(prev))
                .findFirst();
        if (inPlan.isPresent()) {
            MonthDto row = inPlan.get();
            long saved = row.actual() != null
                    ? row.actual()
                    : surplus(transactions.monthTotals(userId, prev));
            return new LastMonthProgress(row.month(), saved, row.planned(), true);
        }
        MonthTotals prevTotals = transactions.monthTotals(userId, prev);
        if (prevTotals.income() == 0 && prevTotals.expense() == 0) {
            return null;
        }
        return new LastMonthProgress(prev.atDay(1), surplus(prevTotals), null, false);
    }

    private static long surplus(MonthTotals totals) {
        return Math.max(0, totals.income() - totals.expense());
    }

    private List<SoonItem> itemsSoon(long userId, LocalDate today) {
        LocalDate limit = today.plusDays(WINDOW_DAYS);
        return inventory.activeItems(userId).stream()
                .flatMap(i -> soon(i, today, limit).stream())
                .sorted(Comparator.comparingLong(SoonItem::daysLeft))
                .toList();
    }

    /** An item can be soon for both reasons (runs out and expires); each is its own row. */
    private static List<SoonItem> soon(InventoryItem i, LocalDate today, LocalDate limit) {
        var p = i.getProduct();
        var out = new java.util.ArrayList<SoonItem>();
        if (!i.getPredictedRunoutOn().isAfter(limit)) {
            out.add(new SoonItem(i.getId(), p.getId(), p.getName(), SoonKind.RUNOUT, i.getPredictedRunoutOn(),
                    ChronoUnit.DAYS.between(today, i.getPredictedRunoutOn())));
        }
        if (i.getExpiryDate() != null && !i.getExpiryDate().isAfter(limit)) {
            out.add(new SoonItem(i.getId(), p.getId(), p.getName(), SoonKind.EXPIRY, i.getExpiryDate(),
                    ChronoUnit.DAYS.between(today, i.getExpiryDate())));
        }
        return out;
    }

    private List<DueBill> billsDue(long userId, LocalDate today) {
        LocalDate limit = today.plusDays(WINDOW_DAYS);
        return bills.active(userId).stream()
                .map(b -> new DueBill(b.getId(), b.getName(), b.getAmount(), BillService.nextDue(b, today),
                        ChronoUnit.DAYS.between(today, BillService.nextDue(b, today))))
                .filter(b -> !b.dueOn().isAfter(limit))
                .sorted(Comparator.comparing(DueBill::dueOn))
                .toList();
    }
}
