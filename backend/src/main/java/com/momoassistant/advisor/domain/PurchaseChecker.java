package com.momoassistant.advisor.domain;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Spec 6.8 — four checks before buying something. Pure function, no Spring dependencies:
 * the service gathers the numbers, this class only decides. Its output is the "facts" the AI may describe.
 */
public final class PurchaseChecker {

    /** A product still in stock counts as a duplicate while more than this share of its life is left. */
    public static final int DUPLICATE_MIN_PERCENT_LEFT = 20;
    /** Bills due within this many days compete with the purchase for the balance. */
    public static final int BILL_WINDOW_DAYS = 7;
    private static final int DAYS_PER_MONTH = 30;

    private PurchaseChecker() {}

    public enum Verdict { OK, CAUTION, AVOID }

    /** The closest cupboard item to what the user wants to buy. */
    public record StockFact(long productId, String name, int percentLeft, long daysLeft, LocalDate runoutOn) {}

    /**
     * @param stock       null when nothing similar is in the cupboard
     * @param budgetLimit null when the category has no budget this month
     * @param goalMonth   null when there is no active savings goal covering this month
     */
    public record Input(String name, long price, StockFact stock, Long budgetLimit, long budgetSpent, long balance,
            long billsDueTotal, GoalMonth goalMonth) {}

    /** What the active plan says about the current month. */
    public record GoalMonth(String goalName, long planned, long slack) {}

    public record Duplicate(boolean found, boolean warn, int thresholdPercent, String productName, int percentLeft,
            long daysLeft, LocalDate runoutOn) {}

    public record BudgetCheck(boolean hasBudget, boolean warn, long limit, long spent, long spentAfter, long overBy) {}

    public record Liquidity(boolean warn, long balance, long balanceAfter, long billsDue, int windowDays) {}

    /** @param delayDays how many days later the goal is reached; null when it cannot be told (nothing planned) */
    public record GoalImpact(boolean hasGoal, boolean warn, String goalName, long monthPlanned, long slack,
            long overflow, Long delayDays) {}

    public record Facts(String name, long price, Duplicate duplicate, BudgetCheck budget, Liquidity liquidity,
            GoalImpact goal, int warningCount, Verdict verdict) {}

    public static Facts check(Input in) {
        Duplicate duplicate = duplicate(in.stock());
        BudgetCheck budget = budget(in);
        Liquidity liquidity = liquidity(in);
        GoalImpact goal = goal(in);

        int warnings = (duplicate.warn() ? 1 : 0) + (budget.warn() ? 1 : 0) + (liquidity.warn() ? 1 : 0)
                + (goal.warn() ? 1 : 0);
        Verdict verdict = warnings == 0 ? Verdict.OK
                : (warnings >= 2 || liquidity.warn()) ? Verdict.AVOID : Verdict.CAUTION;
        return new Facts(in.name(), in.price(), duplicate, budget, liquidity, goal, warnings, verdict);
    }

    private static Duplicate duplicate(StockFact s) {
        if (s == null) {
            return new Duplicate(false, false, DUPLICATE_MIN_PERCENT_LEFT, null, 0, 0, null);
        }
        boolean warn = s.percentLeft() > DUPLICATE_MIN_PERCENT_LEFT;
        return new Duplicate(true, warn, DUPLICATE_MIN_PERCENT_LEFT, s.name(), s.percentLeft(), s.daysLeft(),
                s.runoutOn());
    }

    private static BudgetCheck budget(Input in) {
        if (in.budgetLimit() == null) {
            return new BudgetCheck(false, false, 0, in.budgetSpent(), in.budgetSpent() + in.price(), 0);
        }
        long after = in.budgetSpent() + in.price();
        long over = Math.max(0, after - in.budgetLimit());
        return new BudgetCheck(true, over > 0, in.budgetLimit(), in.budgetSpent(), after, over);
    }

    private static Liquidity liquidity(Input in) {
        long after = in.balance() - in.price();
        boolean warn = in.billsDueTotal() > 0 && after < in.billsDueTotal();
        return new Liquidity(warn, in.balance(), after, in.billsDueTotal(), BILL_WINDOW_DAYS);
    }

    /**
     * overflow = what the purchase takes beyond this month's breathing room;
     * delay = overflow / (planned saving per day).
     */
    private static GoalImpact goal(Input in) {
        GoalMonth g = in.goalMonth();
        if (g == null) {
            return new GoalImpact(false, false, null, 0, 0, 0, 0L);
        }
        long overflow = Math.max(0, in.price() - g.slack());
        Long delay = null;
        if (overflow == 0) {
            delay = 0L;
        } else if (g.planned() > 0) {
            long perDay = Math.max(1, g.planned() / DAYS_PER_MONTH);
            delay = Math.ceilDiv(overflow, perDay);
        }
        return new GoalImpact(true, overflow > 0, g.goalName(), g.planned(), g.slack(), overflow, delay);
    }

    /**
     * Two product names refer to the same thing when one contains the other or they share most words.
     * Inputs are normalised names (see NameNormalizer).
     */
    public static boolean similar(String a, String b) {
        if (a == null || b == null || a.isBlank() || b.isBlank()) {
            return false;
        }
        if (a.equals(b) || a.contains(b) || b.contains(a)) {
            return true;
        }
        Set<String> ta = new HashSet<>(Arrays.asList(a.split(" ")));
        Set<String> tb = new HashSet<>(Arrays.asList(b.split(" ")));
        Set<String> common = new HashSet<>(ta);
        common.retainAll(tb);
        Set<String> all = new HashSet<>(ta);
        all.addAll(tb);
        return (double) common.size() / all.size() >= 0.6;
    }
}
