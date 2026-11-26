package com.momoassistant.inventory.domain;

/**
 * Spec 6.2 — learns a product's real consumption cycle from repeat purchases (EWMA).
 * Pure function, no Spring dependencies.
 */
public final class CycleLearner {

    public static final double ALPHA = 0.5;
    public static final double MIN_RATIO = 0.3;
    public static final double MAX_RATIO = 3.0;

    private CycleLearner() {}

    public enum Outcome {
        /** Observation accepted and blended into the cycle. */
        ACCEPTED,
        /** Bought again far too early (stockpiling) — previous item is still in use. */
        TOO_EARLY,
        /** Gap far too long (forgot to log, stopped using) — ignored for learning. */
        TOO_LATE
    }

    public record Result(Outcome outcome, int cycleDays, double observedPerUnit) {}

    /**
     * @param currentCycle current cycle in days per unit
     * @param elapsedDays  days between the previous purchase and its end (re-purchase or "used up")
     * @param quantity     units bought in the previous purchase
     */
    public static Result learn(int currentCycle, long elapsedDays, int quantity) {
        double observed = (double) elapsedDays / Math.max(1, quantity);
        if (observed < MIN_RATIO * currentCycle) {
            return new Result(Outcome.TOO_EARLY, currentCycle, observed);
        }
        if (observed > MAX_RATIO * currentCycle) {
            return new Result(Outcome.TOO_LATE, currentCycle, observed);
        }
        int updated = (int) Math.round(ALPHA * observed + (1 - ALPHA) * currentCycle);
        return new Result(Outcome.ACCEPTED, Math.max(1, updated), observed);
    }
}
