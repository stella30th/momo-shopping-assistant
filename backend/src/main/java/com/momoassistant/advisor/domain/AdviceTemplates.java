package com.momoassistant.advisor.domain;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import com.momoassistant.advisor.domain.CutSuggester.Kind;
import com.momoassistant.advisor.domain.CutSuggester.Suggestion;
import com.momoassistant.advisor.domain.PurchaseChecker.Facts;
import com.momoassistant.common.money.Vnd;

/** Fixed Vietnamese sentences built from facts. Used when the AI is off, fails, or breaks the number rule. */
public final class AdviceTemplates {

    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private AdviceTemplates() {}

    public static String purchase(Facts f) {
        List<String> parts = new ArrayList<>();
        if (f.duplicate().warn()) {
            parts.add("Bạn vẫn còn \"" + f.duplicate().productName() + "\" (còn " + f.duplicate().percentLeft()
                    + "% vòng đời, dự kiến hết " + f.duplicate().runoutOn().format(DMY) + ")");
        }
        if (f.budget().warn()) {
            parts.add("khoản này làm danh mục vượt ngân sách " + Vnd.format(f.budget().overBy()));
        }
        if (f.liquidity().warn()) {
            parts.add("sau khi mua chỉ còn " + Vnd.format(f.liquidity().balanceAfter()) + ", không đủ cho các khoản sắp phải trả "
                    + Vnd.format(f.liquidity().billsDue()) + " trong " + f.liquidity().windowDays() + " ngày tới");
        }
        if (f.goal().warn()) {
            String delay = f.goal().delayDays() == null ? "" : ", mục tiêu có thể trễ khoảng " + f.goal().delayDays() + " ngày";
            parts.add("khoản này vượt phần dư của tháng " + Vnd.format(f.goal().overflow()) + delay);
        }
        if (parts.isEmpty()) {
            return "Khoản mua này ổn: không trùng đồ đang có, trong ngân sách và không ảnh hưởng mục tiêu. Bạn có thể mua.";
        }
        String joined = String.join("; ", parts);
        String tail = f.verdict() == PurchaseChecker.Verdict.AVOID
                ? ". Nên cân nhắc để sau."
                : ". Bạn cân nhắc trước khi mua nhé.";
        return Character.toUpperCase(joined.charAt(0)) + joined.substring(1) + tail;
    }

    public static String suggestion(Suggestion s) {
        return switch (s.kind()) {
            case CATEGORY_CUT -> "Giảm " + s.percent() + "% chi cho " + s.label() + " (hiện khoảng "
                    + Vnd.format(s.current()) + "/tháng): để dành thêm " + Vnd.format(s.monthlySave()) + "/tháng, "
                    + Vnd.format(s.periodSave()) + " đến hết kế hoạch.";
            case STRETCH_CYCLE -> "Giãn chu kỳ mua " + s.label() + " thêm " + s.percent() + "%: tiết kiệm "
                    + Vnd.format(s.periodSave()) + " đến hết kế hoạch.";
        };
    }

    public static String cutSummary(List<Suggestion> items, long totalPeriodSave) {
        if (items.isEmpty()) {
            return "Chưa có khoản chi nào có thể cắt giảm trong dữ liệu hiện tại.";
        }
        Suggestion top = items.getFirst();
        String what = top.kind() == Kind.CATEGORY_CUT ? "chi cho " + top.label() : "việc mua " + top.label();
        return "Nếu làm theo các gợi ý, bạn để dành thêm khoảng " + Vnd.format(totalPeriodSave)
                + " đến hết kế hoạch. Dễ nhất là bắt đầu từ " + what + ".";
    }
}
