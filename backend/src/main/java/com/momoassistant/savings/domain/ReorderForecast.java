package com.momoassistant.savings.domain;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Spec 6.4: when will each cupboard product have to be bought again, month by month.
 * Pure Java, no Spring.
 */
public final class ReorderForecast {

    private ReorderForecast() {}

    /**
     * One product the user keeps in stock.
     *
     * @param nextNeed  when the current stock ends (earliest of run-out and expiry)
     * @param unitPrice last price paid for one unit
     */
    public record Stock(long productId, String name, LocalDate nextNeed, int cycleDays, long unitPrice) {}

    /** One expected repurchase. */
    public record Reorder(long productId, String name, LocalDate on, long price) {}

    /**
     * @param today stock that already ran out is assumed to be bought again today, then every cycle after
     * @return every month of {@code [first, last]} (in order) with the repurchases falling in it
     */
    public static Map<YearMonth, List<Reorder>> forecast(List<Stock> stock, LocalDate today, YearMonth first,
            YearMonth last) {
        Map<YearMonth, List<Reorder>> byMonth = new LinkedHashMap<>();
        for (YearMonth m = first; !m.isAfter(last); m = m.plusMonths(1)) {
            byMonth.put(m, new ArrayList<>());
        }
        LocalDate start = first.atDay(1);
        LocalDate end = last.atEndOfMonth();
        for (Stock s : stock) {
            if (s.cycleDays() <= 0 || s.unitPrice() <= 0 || s.nextNeed() == null) {
                continue;
            }
            // Already ran out but not bought again yet: it will be bought today.
            LocalDate next = s.nextNeed().isBefore(today) ? today : s.nextNeed();
            // Purchases before the forecast window (e.g. in a month that is already settled) are not counted.
            while (next.isBefore(start)) {
                next = next.plusDays(s.cycleDays());
            }
            while (!next.isAfter(end)) {
                byMonth.get(YearMonth.from(next)).add(new Reorder(s.productId(), s.name(), next, s.unitPrice()));
                next = next.plusDays(s.cycleDays());
            }
        }
        byMonth.values().forEach(list -> list.sort(Comparator.comparing(Reorder::on)));
        return byMonth;
    }

    public static long total(List<Reorder> reorders) {
        return reorders.stream().mapToLong(Reorder::price).sum();
    }
}
