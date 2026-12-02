package com.momoassistant.dashboard;

import java.time.LocalDate;
import java.util.List;

import com.momoassistant.notification.dto.NotificationDtos.NotificationDto;

public final class DashboardDtos {

    private DashboardDtos() {}

    /**
     * Previous completed month's saving result, to ground the goal card in real completed data.
     *
     * @param month   first day of the previous month
     * @param saved   actual savings (closed plan month {@code actual}, or {@code max(0, income - expense)})
     * @param planned target planned for that month (only non-null when {@code inPlan} is true)
     * @param inPlan  true when the previous month was closed inside this savings plan; false when it predates the plan
     */
    public record LastMonthProgress(LocalDate month, long saved, Long planned, boolean inPlan) {}

    /**
     * @param savedSoFar   actual savings of the months already closed
     * @param currentMonth first day of the current app month
     * @param monthPlanned what this month's plan asks to save
     * @param lastMonth    previous month's saving result, or null when there is no data for the previous month
     */
    public record GoalProgress(long id, String name, long targetAmount, long savedSoFar, LocalDate currentMonth,
            long monthPlanned, LastMonthProgress lastMonth, int version, boolean feasible) {}

    public enum SoonKind { RUNOUT, EXPIRY }

    /** A cupboard item that runs out or expires within the next week (already past counts as 0 or less). */
    public record SoonItem(long itemId, long productId, String name, SoonKind kind, LocalDate on, long daysLeft) {}

    public record DueBill(long id, String name, long amount, LocalDate dueOn, long daysLeft) {}

    public record DashboardDto(long balance, long income, long expense, GoalProgress goal, List<SoonItem> itemsSoon, List<DueBill> billsDue,
            List<NotificationDto> notifications, long unreadCount) {}
}
