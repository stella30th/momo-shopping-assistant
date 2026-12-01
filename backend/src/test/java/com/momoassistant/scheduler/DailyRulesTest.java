package com.momoassistant.scheduler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.momoassistant.notification.domain.NotificationType;
import com.momoassistant.notification.service.NotificationService.Draft;
import com.momoassistant.scheduler.DailyRules.BillFacts;
import com.momoassistant.scheduler.DailyRules.BudgetFacts;
import com.momoassistant.scheduler.DailyRules.ItemFacts;

class DailyRulesTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 10);

    private static List<NotificationType> types(DailyRules.Outcome o) {
        return o.drafts().stream().map(Draft::type).toList();
    }

    private static DailyRules.Outcome items(ItemFacts... items) {
        return DailyRules.evaluate(DAY, List.of(items), List.of(), List.of());
    }

    @Test
    void runoutWithinFiveDaysIsFlagged() {
        var o = items(new ItemFacts(1, "Dầu gội", DAY.minusDays(40), DAY.plusDays(5), null));
        assertEquals(List.of(NotificationType.RUNOUT_SOON), types(o));
        assertEquals(DAY.plusDays(5).toString(), o.drafts().getFirst().milestone());
    }

    @Test
    void runoutFarAwayIsQuiet() {
        assertTrue(items(new ItemFacts(1, "Dầu gội", DAY.minusDays(10), DAY.plusDays(6), null)).drafts().isEmpty());
    }

    @Test
    void missedRunoutWindowStillNotifies() {
        var o = items(new ItemFacts(1, "Cà phê", DAY.minusDays(30), DAY.minusDays(2), null));
        assertEquals(List.of(NotificationType.RUNOUT_SOON), types(o));
    }

    @Test
    void expirySoonWithinSevenDays() {
        var o = items(new ItemFacts(1, "Sữa chua", DAY.minusDays(3), DAY.plusDays(30), DAY.plusDays(7)));
        assertEquals(List.of(NotificationType.EXPIRY_SOON), types(o));
        assertTrue(o.expiredItemIds().isEmpty());
    }

    @Test
    void pastExpiryExpiresItemAndSkipsRunout() {
        var o = items(new ItemFacts(7, "Sữa chua", DAY.minusDays(20), DAY.plusDays(1), DAY.minusDays(1)));
        assertEquals(List.of(NotificationType.EXPIRED), types(o));
        assertEquals(List.of(7L), o.expiredItemIds());
    }

    @Test
    void itemBoughtAfterReplayedDayIsIgnored() {
        assertTrue(items(new ItemFacts(1, "Serum", DAY.plusDays(1), DAY.plusDays(2), DAY.minusDays(1))).drafts().isEmpty());
    }

    @Test
    void billDueWithinThreeDays() {
        var due = new BillFacts(1, "Tiền nhà", 3_500_000, DAY.plusDays(3));
        var later = new BillFacts(2, "Điện nước", 600_000, DAY.plusDays(4));
        var o = DailyRules.evaluate(DAY, List.of(), List.of(due, later), List.of());
        assertEquals(1, o.drafts().size());
        assertEquals(1L, o.drafts().getFirst().refId());
        assertTrue(o.drafts().getFirst().body().contains("3.500.000đ"));
    }

    @Test
    void budgetOverOncePerMonth() {
        var month = YearMonth.from(DAY);
        var over = new BudgetFacts(3, "Ăn vặt", month, 800_000, 900_000);
        var ok = new BudgetFacts(4, "Mua sắm", month, 1_500_000, 1_500_000);
        var o = DailyRules.evaluate(DAY, List.of(), List.of(), List.of(over, ok));
        assertEquals(List.of(NotificationType.BUDGET_OVER), types(o));
        assertEquals("2026-12", o.drafts().getFirst().milestone());
    }
}
