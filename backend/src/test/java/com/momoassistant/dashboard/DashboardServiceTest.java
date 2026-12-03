package com.momoassistant.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.momoassistant.bill.service.BillService;
import com.momoassistant.common.time.AppClock;
import com.momoassistant.inventory.service.InventoryService;
import com.momoassistant.notification.service.NotificationService;
import com.momoassistant.savings.domain.SavingsGoal;
import com.momoassistant.savings.dto.SavingsDtos.GoalDto;
import com.momoassistant.savings.dto.SavingsDtos.MonthDto;
import com.momoassistant.savings.dto.SavingsDtos.PlanDto;
import com.momoassistant.savings.service.SavingsPlanService;
import com.momoassistant.transaction.dto.TransactionDtos.MonthSummary;
import com.momoassistant.transaction.dto.TransactionDtos.MonthTotals;
import com.momoassistant.transaction.service.TransactionService;

class DashboardServiceTest {

    private static final long USER_ID = 1L;

    private AppClock clock;
    private TransactionService transactions;
    private SavingsPlanService savings;
    private DashboardService service;

    @BeforeEach
    void setUp() {
        clock = mock(AppClock.class);
        transactions = mock(TransactionService.class);
        InventoryService inventory = mock(InventoryService.class);
        BillService bills = mock(BillService.class);
        savings = mock(SavingsPlanService.class);
        NotificationService notifications = mock(NotificationService.class);

        when(inventory.activeItems(USER_ID)).thenReturn(List.of());
        when(bills.active(USER_ID)).thenReturn(List.of());
        when(notifications.list(USER_ID, DashboardService.LATEST_NOTIFICATIONS)).thenReturn(List.of());
        when(notifications.unreadCount(USER_ID)).thenReturn(0L);

        service = new DashboardService(clock, transactions, inventory, bills, savings, notifications);
    }

    @Test
    void lastMonthInsideClosedPlanUsesPlanActualAndPlanned() {
        LocalDate today = LocalDate.of(2027, 1, 1);
        when(clock.today(USER_ID)).thenReturn(today);
        when(transactions.summary(USER_ID, YearMonth.of(2027, 1)))
                .thenReturn(new MonthSummary("2027-01", 0, 0, 28_697_000, today));

        GoalDto goal = new GoalDto(10L, "Nhật Bản", 30_000_000, LocalDate.of(2026, 12, 1), 6,
                SavingsGoal.Status.ACTIVE, 3);
        MonthDto decClosed = new MonthDto(LocalDate.of(2026, 12, 1), 15_000_000, 4_650_000, 2_600_000, 1_315_000,
                750_000, 5_685_000, 5_430_000, 5_000_000L, null, List.of());
        MonthDto janOpen = new MonthDto(LocalDate.of(2027, 1, 1), 15_000_000, 4_650_000, 2_600_000, 815_000,
                750_000, 6_185_000, 5_960_000, null, null, List.of());
        when(savings.list(USER_ID)).thenReturn(List.of(goal));
        when(savings.plan(USER_ID, 10L, null))
                .thenReturn(new PlanDto(goal, 3, List.of(), List.of(decClosed, janOpen), 29_570_000, 5_000_000,
                        false, 430_000, null));

        var dto = service.get(USER_ID);
        assertThat(dto.goal().currentMonth()).isEqualTo(LocalDate.of(2027, 1, 1));
        assertThat(dto.goal().monthPlanned()).isEqualTo(5_960_000);
        assertThat(dto.goal().lastMonth()).isNotNull();
        assertThat(dto.goal().lastMonth().inPlan()).isTrue();
        assertThat(dto.goal().lastMonth().month()).isEqualTo(LocalDate.of(2026, 12, 1));
        assertThat(dto.goal().lastMonth().saved()).isEqualTo(5_000_000);
        assertThat(dto.goal().lastMonth().planned()).isEqualTo(5_430_000);
    }

    @Test
    void lastMonthInsideUnclosedPlanKeepsPlannedTargetAndUsesMonthTotals() {
        LocalDate today = LocalDate.of(2027, 1, 1);
        when(clock.today(USER_ID)).thenReturn(today);
        when(transactions.summary(USER_ID, YearMonth.of(2027, 1)))
                .thenReturn(new MonthSummary("2027-01", 0, 0, 28_697_000, today));
        when(transactions.monthTotals(USER_ID, YearMonth.of(2026, 12)))
                .thenReturn(new MonthTotals(15_000_000, 10_000_000));

        GoalDto goal = new GoalDto(10L, "Nhật Bản", 30_000_000, LocalDate.of(2026, 12, 1), 6,
                SavingsGoal.Status.ACTIVE, 2);
        MonthDto decStillOpen = new MonthDto(LocalDate.of(2026, 12, 1), 15_000_000, 4_650_000, 2_600_000, 1_315_000,
                750_000, 5_685_000, 5_430_000, null, null, List.of());
        MonthDto janOpen = new MonthDto(LocalDate.of(2027, 1, 1), 15_000_000, 4_650_000, 2_600_000, 815_000,
                750_000, 6_185_000, 5_960_000, null, null, List.of());
        when(savings.list(USER_ID)).thenReturn(List.of(goal));
        when(savings.plan(USER_ID, 10L, null))
                .thenReturn(new PlanDto(goal, 2, List.of(), List.of(decStillOpen, janOpen), 30_000_000, 0,
                        true, 0, null));

        var dto = service.get(USER_ID);
        assertThat(dto.goal().lastMonth()).isNotNull();
        assertThat(dto.goal().lastMonth().inPlan()).isTrue();
        assertThat(dto.goal().lastMonth().month()).isEqualTo(LocalDate.of(2026, 12, 1));
        assertThat(dto.goal().lastMonth().saved()).isEqualTo(5_000_000);
        assertThat(dto.goal().lastMonth().planned()).isEqualTo(5_430_000);
        verify(transactions, never()).summary(USER_ID, YearMonth.of(2026, 12));
    }

    @Test
    void lastMonthBeforePlanStartFallsBackToPreviousMonthSurplus() {
        LocalDate today = LocalDate.of(2026, 12, 2);
        when(clock.today(USER_ID)).thenReturn(today);
        when(transactions.summary(USER_ID, YearMonth.of(2026, 12)))
                .thenReturn(new MonthSummary("2026-12", 0, 0, 24_190_000, today));
        when(transactions.monthTotals(USER_ID, YearMonth.of(2026, 11)))
                .thenReturn(new MonthTotals(15_000_000, 9_230_000));

        GoalDto goal = new GoalDto(10L, "Nhật Bản", 30_000_000, LocalDate.of(2026, 12, 1), 6,
                SavingsGoal.Status.ACTIVE, 1);
        MonthDto decOpen = new MonthDto(LocalDate.of(2026, 12, 1), 15_000_000, 4_650_000, 2_600_000, 1_315_000,
                750_000, 5_685_000, 5_430_000, null, null, List.of());
        when(savings.list(USER_ID)).thenReturn(List.of(goal));
        when(savings.plan(USER_ID, 10L, null))
                .thenReturn(new PlanDto(goal, 1, List.of(), List.of(decOpen), 30_000_000, 0, true, 0, null));

        var dto = service.get(USER_ID);
        assertThat(dto.goal().currentMonth()).isEqualTo(LocalDate.of(2026, 12, 1));
        assertThat(dto.goal().lastMonth()).isNotNull();
        assertThat(dto.goal().lastMonth().inPlan()).isFalse();
        assertThat(dto.goal().lastMonth().month()).isEqualTo(LocalDate.of(2026, 11, 1));
        assertThat(dto.goal().lastMonth().saved()).isEqualTo(5_770_000);
        assertThat(dto.goal().lastMonth().planned()).isNull();
        verify(transactions, never()).summary(USER_ID, YearMonth.of(2026, 11));
    }

    @Test
    void lastMonthIsNullWhenPreviousMonthHasNoTransactions() {
        LocalDate today = LocalDate.of(2026, 12, 2);
        when(clock.today(USER_ID)).thenReturn(today);
        when(transactions.summary(USER_ID, YearMonth.of(2026, 12)))
                .thenReturn(new MonthSummary("2026-12", 0, 0, 0, today));
        when(transactions.monthTotals(USER_ID, YearMonth.of(2026, 11)))
                .thenReturn(new MonthTotals(0, 0));

        GoalDto goal = new GoalDto(10L, "Quỹ mới", 10_000_000, LocalDate.of(2026, 12, 1), 5,
                SavingsGoal.Status.ACTIVE, 1);
        MonthDto decOpen = new MonthDto(LocalDate.of(2026, 12, 1), 10_000_000, 0, 0, 0,
                500_000, 9_500_000, 2_000_000, null, null, List.of());
        when(savings.list(USER_ID)).thenReturn(List.of(goal));
        when(savings.plan(USER_ID, 10L, null))
                .thenReturn(new PlanDto(goal, 1, List.of(), List.of(decOpen), 10_000_000, 0, true, 0, null));

        var dto = service.get(USER_ID);
        assertThat(dto.goal().lastMonth()).isNull();
    }
}
