package com.momoassistant.advisor.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.momoassistant.category.domain.Elasticity;

/**
 * Spec 6.7 — where the user could spend less to reach a savings goal.
 * Ranks flexible spending: everyday categories get a spending cut, cupboard products get a longer cycle.
 * Pure function, no Spring dependencies; the amounts come from here, the AI only words them.
 */
public final class CutSuggester {

    /** Everyday categories: cut this share of the recent monthly average. */
    public static final int CATEGORY_CUT_PERCENT = 20;
    /** Cupboard products: stretch the cycle by this share (spec: 20%). */
    public static final int CYCLE_STRETCH_PERCENT = 20;
    public static final int MAX_SUGGESTIONS = 6;

    private CutSuggester() {}

    public enum Kind { CATEGORY_CUT, STRETCH_CYCLE }

    /** Average monthly spending of a non-cupboard category over the recent months. */
    public record CategorySpend(String code, String name, Elasticity elasticity, long monthlyAverage) {}

    /** A cupboard product that is bought again and again. */
    public record Stock(long productId, String name, Elasticity elasticity, int cycleDays, long unitPrice) {}

    /**
     * @param refId       product id for STRETCH_CYCLE, null for categories
     * @param monthlySave what this saves per month on average
     * @param periodSave  what this saves over the goal's remaining period
     */
    public record Suggestion(Kind kind, String code, Long refId, String label, Elasticity elasticity, long current,
            long monthlySave, long periodSave, int percent) {}

    /**
     * @param periodDays days left until the goal ends (at least 1)
     * @param months     months left until the goal ends (at least 1)
     */
    public static List<Suggestion> suggest(List<CategorySpend> spending, List<Stock> stock, int periodDays, int months) {
        int days = Math.max(1, periodDays);
        int m = Math.max(1, months);
        List<Suggestion> result = new ArrayList<>();

        for (CategorySpend c : spending) {
            if (c.elasticity() == Elasticity.ESSENTIAL || c.monthlyAverage() <= 0) {
                continue;
            }
            long monthly = c.monthlyAverage() * CATEGORY_CUT_PERCENT / 100;
            if (monthly > 0) {
                result.add(new Suggestion(Kind.CATEGORY_CUT, c.code(), null, c.name(), c.elasticity(),
                        c.monthlyAverage(), monthly, monthly * m, CATEGORY_CUT_PERCENT));
            }
        }

        for (Stock s : stock) {
            if (s.elasticity() == Elasticity.ESSENTIAL || s.cycleDays() <= 0 || s.unitPrice() <= 0) {
                continue;
            }
            long stretched = Math.max(s.cycleDays() + 1, (long) s.cycleDays() * (100 + CYCLE_STRETCH_PERCENT) / 100);
            long before = days / s.cycleDays();
            long after = days / stretched;
            long periodSave = (before - after) * s.unitPrice();
            if (periodSave > 0) {
                result.add(new Suggestion(Kind.STRETCH_CYCLE, null, s.productId(), s.name(), s.elasticity(),
                        s.unitPrice(), periodSave / m, periodSave, CYCLE_STRETCH_PERCENT));
            }
        }

        // Most discretionary first (spec: DISCRETIONARY before FLEXIBLE), then the biggest saving.
        result.sort(Comparator.<Suggestion>comparingInt(s -> s.elasticity() == Elasticity.DISCRETIONARY ? 0 : 1)
                .thenComparing(Comparator.comparingLong(Suggestion::periodSave).reversed()));
        return result.size() > MAX_SUGGESTIONS ? List.copyOf(result.subList(0, MAX_SUGGESTIONS)) : List.copyOf(result);
    }
}
