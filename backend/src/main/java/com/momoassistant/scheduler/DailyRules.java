package com.momoassistant.scheduler;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import com.momoassistant.common.money.Vnd;
import com.momoassistant.notification.domain.NotificationType;
import com.momoassistant.notification.service.NotificationService.Draft;

/**
 * Pure rules of the daily job (spec 6.3) for one user on one day. No Spring, no repositories.
 * Reminders fire once the deadline is inside the window, including when the window was skipped
 * (dedupe keys keep it to one notice per deadline).
 */
public final class DailyRules {

    public static final int RUNOUT_SOON_DAYS = 5;
    public static final int EXPIRY_SOON_DAYS = 7;
    public static final int BILL_DUE_DAYS = 3;

    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private DailyRules() {}

    public record ItemFacts(long id, String name, LocalDate purchasedOn, LocalDate predictedRunoutOn, LocalDate expiryDate) {}

    /** {@code nextDue} = first due date on or after the day being checked. */
    public record BillFacts(long id, String name, long amount, LocalDate nextDue) {}

    public record BudgetFacts(long id, String categoryName, YearMonth month, long limit, long spent) {}

    public record Outcome(List<Draft> drafts, List<Long> expiredItemIds) {}

    public static Outcome evaluate(LocalDate day, List<ItemFacts> items, List<BillFacts> bills, List<BudgetFacts> budgets) {
        List<Draft> drafts = new ArrayList<>();
        List<Long> expired = new ArrayList<>();

        for (ItemFacts i : items) {
            if (i.purchasedOn().isAfter(day)) {
                continue; // bought "later" than the day being replayed
            }
            if (i.expiryDate() != null && i.expiryDate().isBefore(day)) {
                expired.add(i.id());
                drafts.add(new Draft(NotificationType.EXPIRED, "Đã hết hạn: " + i.name(),
                        "Hạn sử dụng là " + DMY.format(i.expiryDate()) + ". Món đã được chuyển khỏi tủ đồ.",
                        "INVENTORY_ITEM", i.id(), i.expiryDate().toString()));
                continue;
            }
            if (i.expiryDate() != null) {
                long left = ChronoUnit.DAYS.between(day, i.expiryDate());
                if (left <= EXPIRY_SOON_DAYS) {
                    drafts.add(new Draft(NotificationType.EXPIRY_SOON, "Sắp hết hạn: " + i.name(),
                            "Hạn sử dụng " + DMY.format(i.expiryDate()) + " (" + inDays(left) + "). Ưu tiên dùng trước.",
                            "INVENTORY_ITEM", i.id(), i.expiryDate().toString()));
                }
            }
            long runout = ChronoUnit.DAYS.between(day, i.predictedRunoutOn());
            if (runout <= RUNOUT_SOON_DAYS) {
                String when = runout < 0
                        ? "Dự kiến đã hết từ " + DMY.format(i.predictedRunoutOn()) + "."
                        : "Dự kiến hết vào " + DMY.format(i.predictedRunoutOn()) + " (" + inDays(runout) + ").";
                drafts.add(new Draft(NotificationType.RUNOUT_SOON, "Sắp hết: " + i.name(),
                        when + " Nhớ lên danh sách mua lại.",
                        "INVENTORY_ITEM", i.id(), i.predictedRunoutOn().toString()));
            }
        }

        for (BillFacts b : bills) {
            long left = ChronoUnit.DAYS.between(day, b.nextDue());
            if (left >= 0 && left <= BILL_DUE_DAYS) {
                drafts.add(new Draft(NotificationType.BILL_DUE, "Sắp đến hạn: " + b.name(),
                        Vnd.format(b.amount()) + " đến hạn " + DMY.format(b.nextDue()) + " (" + inDays(left) + ").",
                        "RECURRING_BILL", b.id(), b.nextDue().toString()));
            }
        }

        for (BudgetFacts g : budgets) {
            if (g.spent() > g.limit()) {
                drafts.add(new Draft(NotificationType.BUDGET_OVER, "Vượt ngân sách: " + g.categoryName(),
                        "Tháng " + g.month().getMonthValue() + "/" + g.month().getYear() + " đã chi "
                                + Vnd.format(g.spent()) + " / " + Vnd.format(g.limit())
                                + " (vượt " + Vnd.format(g.spent() - g.limit()) + ").",
                        "BUDGET", g.id(), g.month().toString()));
            }
        }
        return new Outcome(drafts, expired);
    }

    private static String inDays(long days) {
        return days == 0 ? "hôm nay" : days == 1 ? "ngày mai" : "còn " + days + " ngày";
    }
}
