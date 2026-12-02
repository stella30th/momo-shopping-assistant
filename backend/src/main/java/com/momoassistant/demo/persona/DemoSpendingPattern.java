package com.momoassistant.demo.persona;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import com.momoassistant.demo.persona.PersonaData.Money;
import com.momoassistant.demo.persona.PersonaData.Purchase;
import com.momoassistant.transaction.domain.TransactionSource;

/**
 * What Linh spends on an ordinary day, for the days the demo clock skips. Pure: no Spring, no database.
 *
 * <p>Nothing is invented. Her own statement of 09–11/2026 is replayed, one month per simulated month in turn, so
 * every month totals what she really spent in one of the three. Left out on purpose:
 * <ul>
 *   <li>income and recurring bills (rent, gym, ...): they are scheduled, see {@code DemoDayPlan};</li>
 *   <li>everything that has product details (cupboard items, with their receipts): scanning receipts is shown
 *       with real uploads, never with made-up items. Clothes bought online are kept as plain spending, named
 *       after the shop only.</li>
 * </ul>
 */
public final class DemoSpendingPattern {

    /** Complete months of the sample statement, replayed in rotation. */
    static final List<YearMonth> SOURCE_MONTHS = List.of(YearMonth.of(2026, 9), YearMonth.of(2026, 10), YearMonth.of(2026, 11));

    /** Parts of a description that only make sense on the original date ("nghỉ lễ 2/9", "chiều thứ Tư", "Halloween"). */
    private static final Pattern DATE_SPECIFIC = Pattern.compile(
            "\\s*(cuối tuần|(chiều )?thứ \\p{L}+|(nghỉ lễ|liên hoan) \\d+/\\d+|Trung Thu|Halloween)", Pattern.CASE_INSENSITIVE);

    private final Map<YearMonth, List<Money>> bySourceMonth;

    private DemoSpendingPattern(Map<YearMonth, List<Money>> bySourceMonth) {
        this.bySourceMonth = bySourceMonth;
    }

    public static DemoSpendingPattern from(PersonaData data) {
        Map<YearMonth, List<Money>> byMonth = new LinkedHashMap<>();
        SOURCE_MONTHS.forEach(m -> byMonth.put(m, new ArrayList<>()));

        for (Money m : data.money()) {
            if (!m.income() && m.source() != TransactionSource.BILL) {
                add(byMonth, m.date(), m.description(), m.amount(), m.categoryCode());
            }
        }
        for (Purchase p : data.purchases()) {
            if (p.inStatement() && "SHOPPING".equals(p.categoryCode())) {
                add(byMonth, p.date(), "Mua sắm online · " + p.merchant(), p.unitPrice() * p.quantity(), p.categoryCode());
            }
        }
        byMonth.forEach((month, rows) -> {
            if (rows.isEmpty()) {
                throw new IllegalStateException("The sample data has no spending in " + month);
            }
            rows.sort(Comparator.comparing(Money::date));
        });
        return new DemoSpendingPattern(byMonth);
    }

    private static void add(Map<YearMonth, List<Money>> byMonth, LocalDate date, String description, long amount,
            String categoryCode) {
        List<Money> rows = byMonth.get(YearMonth.from(date));
        if (rows != null) {
            // MANUAL, not CSV: these rows must never be mistaken for statement lines when a receipt is matched to a payment.
            rows.add(new Money(date, clean(description), amount, false, categoryCode, TransactionSource.MANUAL));
        }
    }

    static String clean(String description) {
        return DATE_SPECIFIC.matcher(description).replaceAll("").trim();
    }

    /**
     * Spending of one simulated day, dated {@code day}. The month it replays alternates; days that the replayed month
     * has and this month lacks (day 31 in a 30-day month) are folded into the last day, so no amount is lost.
     */
    public List<Money> livingOn(LocalDate day) {
        List<Money> rows = bySourceMonth.get(SOURCE_MONTHS.get(Math.floorMod(day.getYear() * 12 + day.getMonthValue(), SOURCE_MONTHS.size())));
        int dom = day.getDayOfMonth();
        boolean lastDay = dom == day.lengthOfMonth();
        List<Money> result = new ArrayList<>();
        for (Money m : rows) {
            int d = m.date().getDayOfMonth();
            if (d == dom || (lastDay && d > dom)) {
                result.add(new Money(day, m.description(), m.amount(), false, m.categoryCode(), m.source()));
            }
        }
        return result;
    }

    /** Spending per category over a whole month, for checks and documentation. */
    public Map<String, Long> monthTotals(YearMonth month) {
        Map<String, Long> totals = new LinkedHashMap<>();
        for (LocalDate d = month.atDay(1); !d.isAfter(month.atEndOfMonth()); d = d.plusDays(1)) {
            livingOn(d).forEach(m -> totals.merge(m.categoryCode(), m.amount(), Long::sum));
        }
        return totals;
    }
}
