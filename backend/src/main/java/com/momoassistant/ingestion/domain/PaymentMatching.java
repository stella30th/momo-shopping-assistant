package com.momoassistant.ingestion.domain;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

/**
 * Recognises one payment that reached the app twice: once as a scanned receipt (split per item),
 * once as a bank/e-wallet statement row (one line for the whole bill). Buying the same product twice
 * is two payments and is never matched — we compare payments (date + total), not products.
 */
public final class PaymentMatching {

    /** Card/e-wallet payments can post a few days after the purchase. */
    public static final int WINDOW_DAYS = 3;
    /** Rounding when tax is spread over lines can leave a few dong. */
    public static final long AMOUNT_TOLERANCE = 1_000;

    private PaymentMatching() {}

    public record Payment(long id, LocalDate date, long amount) {}

    public static boolean matches(LocalDate dateA, long amountA, LocalDate dateB, long amountB) {
        return Math.abs(amountA - amountB) <= AMOUNT_TOLERANCE
                && Math.abs(ChronoUnit.DAYS.between(dateA, dateB)) <= WINDOW_DAYS;
    }

    /** Best candidate for one payment: closest amount, then closest date. */
    public static Optional<Payment> best(LocalDate date, long amount, Collection<Payment> candidates) {
        return candidates.stream()
                .filter(c -> matches(date, amount, c.date(), c.amount()))
                .min((a, b) -> {
                    int byAmount = Long.compare(Math.abs(a.amount() - amount), Math.abs(b.amount() - amount));
                    return byAmount != 0 ? byAmount
                            : Long.compare(Math.abs(ChronoUnit.DAYS.between(date, a.date())),
                                    Math.abs(ChronoUnit.DAYS.between(date, b.date())));
                });
    }

    /**
     * Pairs statement rows with receipts, each receipt used at most once.
     *
     * @return statement row id → receipt payment id
     */
    public static Map<Long, Long> pair(List<Payment> statementRows, List<Payment> receipts) {
        Map<Long, Long> result = new TreeMap<>();
        Set<Long> used = new HashSet<>();
        for (Payment row : statementRows) {
            List<Payment> free = new ArrayList<>(receipts.stream().filter(r -> !used.contains(r.id())).toList());
            best(row.date(), row.amount(), free).ifPresent(r -> {
                used.add(r.id());
                result.put(row.id(), r.id());
            });
        }
        return result;
    }
}
