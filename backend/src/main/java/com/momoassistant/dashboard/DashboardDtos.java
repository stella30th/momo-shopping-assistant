package com.momoassistant.dashboard;

import java.time.LocalDate;
import java.util.List;

import com.momoassistant.notification.dto.NotificationDtos.NotificationDto;

public final class DashboardDtos {

    private DashboardDtos() {}

    /**
     * @param savedSoFar    actual savings of the months already closed
     * @param monthPlanned  what this month's plan asks to save
     * @param monthSoFar    income minus spending so far this month (never negative)
     */
    public record GoalProgress(long id, String name, long targetAmount, long savedSoFar, long monthPlanned,
            long monthSoFar, int version, boolean feasible) {}

    public enum SoonKind { RUNOUT, EXPIRY }

    /** A cupboard item that runs out or expires within the next week (already past counts as 0 or less). */
    public record SoonItem(long itemId, long productId, String name, SoonKind kind, LocalDate on, long daysLeft) {}

    public record DueBill(long id, String name, long amount, LocalDate dueOn, long daysLeft) {}

    public record DashboardDto(long balance, long income, long expense, GoalProgress goal, List<SoonItem> itemsSoon, List<DueBill> billsDue,
            List<NotificationDto> notifications, long unreadCount) {}
}
