package com.momoassistant.ingestion.domain;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * One long receipt photographed in several overlapping shots can list the lines at the overlap twice.
 * A repeated line (same name, quantity and price) is dropped only when the printed total proves it: the lines
 * exceed the total by exactly the price of the repeats. A product really bought twice is part of the total,
 * so it is never dropped. Pure Java, no Spring.
 */
public final class OverlapDeduplicator {

    /** Printed totals can differ from the sum of lines by rounding. */
    private static final long TOLERANCE = 1_000;
    /** Keeps the subset search tiny; an overlap is a handful of lines. */
    private static final int MAX_CANDIDATES = 12;
    /** Characters of the name (spaces removed) that must match; price and quantity must match exactly. */
    private static final int NAME_PREFIX = 10;

    private OverlapDeduplicator() {}

    /** @param key normalized product name */
    public record Line(String key, int quantity, long unitPrice) {
        long amount() {
            return unitPrice * quantity;
        }
    }

    /** @return indexes of the repeated lines to drop (empty when the total does not prove any) */
    public static List<Integer> duplicatesToDrop(List<Line> lines, Long total) {
        if (total == null || total <= 0) {
            return List.of();
        }
        long sum = lines.stream().mapToLong(Line::amount).sum();
        long excess = sum - total;
        if (excess <= TOLERANCE) {
            return List.of();
        }

        // Later occurrences of a line already seen (same name, quantity, price).
        Map<String, Integer> seen = new HashMap<>();
        List<Integer> repeats = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            Line l = lines.get(i);
            // The same printed line can be transcribed a little differently in each photo: compare the start only.
            String name = l.key() == null ? "" : l.key().replace(" ", "");
            String id = name.substring(0, Math.min(NAME_PREFIX, name.length())) + "|" + l.quantity() + "|" + l.unitPrice();
            if (seen.merge(id, 1, Integer::sum) > 1) {
                repeats.add(i);
            }
        }
        if (repeats.isEmpty() || repeats.size() > MAX_CANDIDATES) {
            return List.of();
        }

        // Smallest set of repeats whose price is exactly the excess.
        List<Integer> best = null;
        for (int mask = 1; mask < 1 << repeats.size(); mask++) {
            long dropped = 0;
            List<Integer> chosen = new ArrayList<>();
            for (int b = 0; b < repeats.size(); b++) {
                if ((mask & (1 << b)) != 0) {
                    dropped += lines.get(repeats.get(b)).amount();
                    chosen.add(repeats.get(b));
                }
            }
            if (Math.abs(excess - dropped) <= TOLERANCE && (best == null || chosen.size() < best.size())) {
                best = chosen;
            }
        }
        return best == null ? List.of() : best;
    }
}
