package com.momoassistant.savings.domain;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Spec 6.5: uneven ("equal breathing room") savings allocation. Months with many repurchases have a low
 * capacity and save less; every month keeps the same slack λ; the plan adds up to the goal exactly.
 * Pure Java, no Spring.
 */
public final class SavingsAllocator {

    /** Buffer kept aside every month, as a percent of income. */
    public static final int BUFFER_PERCENT = 5;
    /** Planned amounts are multiples of this. */
    public static final long ROUND_TO = 10_000;

    private SavingsAllocator() {}

    public record MonthInput(YearMonth month, long income, long fixed, long living, long reorder) {

        public long buffer() {
            return income * BUFFER_PERCENT / 100;
        }

        /** What could be saved this month at most (never negative). */
        public long capacity() {
            return Math.max(0, income - fixed - living - reorder - buffer());
        }
    }

    public record MonthPlan(MonthInput input, long capacity, long planned) {}

    /**
     * @param shortfall how much is missing when the goal is not reachable (0 when feasible)
     * @param minMonths months needed at the average capacity when not feasible, else null
     */
    public record Plan(List<MonthPlan> months, long goal, boolean feasible, long shortfall, Integer minMonths) {

        public long plannedTotal() {
            return months.stream().mapToLong(MonthPlan::planned).sum();
        }
    }

    public static Plan allocate(List<MonthInput> inputs, long goal) {
        int n = inputs.size();
        long[] capacity = inputs.stream().mapToLong(MonthInput::capacity).toArray();
        long totalCapacity = Arrays.stream(capacity).sum();

        if (goal <= 0) {
            return plan(inputs, capacity, new long[n], goal, true, 0, null);
        }
        if (n == 0 || totalCapacity < goal) {
            // Not reachable: save everything possible and say how much is missing.
            long average = n == 0 ? 0 : totalCapacity / n;
            Integer minMonths = average > 0 ? (int) Math.min(600, (goal + average - 1) / average) : null;
            long[] all = Arrays.stream(capacity).map(c -> c / ROUND_TO * ROUND_TO).toArray();
            return plan(inputs, capacity, all, goal, false, goal - Arrays.stream(all).sum(), minMonths);
        }

        // Water-filling: every month keeps the same slack λ; months that cannot afford it save nothing.
        boolean[] active = new boolean[n];
        Arrays.fill(active, true);
        double lambda;
        while (true) {
            long sum = 0;
            int count = 0;
            for (int i = 0; i < n; i++) {
                if (active[i]) {
                    sum += capacity[i];
                    count++;
                }
            }
            lambda = (double) (sum - goal) / count;
            boolean changed = false;
            for (int i = 0; i < n; i++) {
                if (active[i] && capacity[i] - lambda < 0) {
                    active[i] = false;
                    changed = true;
                }
            }
            if (!changed) {
                break;
            }
        }

        long[] planned = new long[n];
        for (int i = 0; i < n; i++) {
            if (active[i]) {
                long exact = (long) Math.floor(capacity[i] - lambda);
                planned[i] = Math.max(0, exact / ROUND_TO * ROUND_TO);
            }
        }
        // Rounding leftovers go to the month with the most room, so the plan adds up to the goal exactly.
        long residual = goal - Arrays.stream(planned).sum();
        int roomiest = IntStream.range(0, n).boxed().max(Comparator.comparingLong(i -> capacity[i])).orElseThrow();
        planned[roomiest] += residual;
        return plan(inputs, capacity, planned, goal, true, 0, null);
    }

    private static Plan plan(List<MonthInput> inputs, long[] capacity, long[] planned, long goal, boolean feasible,
            long shortfall, Integer minMonths) {
        List<MonthPlan> months = new ArrayList<>();
        for (int i = 0; i < inputs.size(); i++) {
            months.add(new MonthPlan(inputs.get(i), capacity[i], planned[i]));
        }
        return new Plan(months, goal, feasible, shortfall, minMonths);
    }
}
