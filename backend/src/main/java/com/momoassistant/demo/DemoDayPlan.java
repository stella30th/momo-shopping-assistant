package com.momoassistant.demo;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.momoassistant.demo.persona.DemoSpendingPattern;
import com.momoassistant.demo.persona.PersonaData.Money;
import com.momoassistant.transaction.domain.TransactionSource;
import com.momoassistant.transaction.domain.TransactionType;

/**
 * Which transactions the demo account is missing on a simulated day. Pure: no Spring, no database.
 *
 * <p>The savings plan only needs three things from the days it skips: the pay that comes in, the fixed bills that
 * go out, and everyday spending. A month is closed as income − spending (spec 6.6), and the next forecasts average
 * those months. Items and receipts are not needed, and are left to the real receipt flow.
 *
 * <p>The answer is "what is missing", never "what to add", so asking again for a day that was already filled
 * gives nothing. That is what keeps repeated or overlapping time travel free of duplicates.
 */
public final class DemoDayPlan {

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MM/yyyy");

    private DemoDayPlan() {}

    /** A transaction the account already has this month. */
    public record Existing(LocalDate date, TransactionType type, long amount, String categoryCode, String description) {}

    /**
     * An active recurring bill and its due date in the month being processed.
     *
     * @param settledMonth 1st of the latest month already accounted for (null: none); that month and earlier are
     *                     never recorded, however the bill was edited since
     */
    public record BillDue(long id, String name, String categoryCode, long amount, LocalDate dueOn, LocalDate settledMonth) {}

    /**
     * @param missing      transactions to add
     * @param settledBills bills whose payment for the day's month is now accounted for, to be marked so
     *                     (recorded just now, or found already paid by other means)
     */
    public record Plan(List<Money> missing, List<Long> settledBills) {}

    /**
     * @param day       the simulated day being passed
     * @param salary    monthly pay, received on the 1st
     * @param bills     active bills, with their due date in {@code day}'s month
     * @param monthRows everything the account already has in {@code day}'s month, past or future of {@code day}
     *                  (an earlier trip may have gone beyond it and come back)
     */
    public static Plan plan(LocalDate day, long salary, List<BillDue> bills, DemoSpendingPattern pattern,
            List<Existing> monthRows) {
        YearMonth month = YearMonth.from(day);
        List<Money> missing = new ArrayList<>();
        List<Long> settledBills = new ArrayList<>();
        List<Existing> expenses = new ArrayList<>(monthRows.stream().filter(e -> e.type() == TransactionType.EXPENSE).toList());

        // Pay: due on the 1st. Entered by hand counts too (the demo script suggests it), as long as it is a full pay.
        boolean paid = monthRows.stream().anyMatch(e -> e.type() == TransactionType.INCOME && e.amount() >= salary);
        if (!paid) {
            missing.add(new Money(month.atDay(1), "Công ty TNHH Creative Media thanh toán lương tháng "
                    + month.minusMonths(1).format(MONTH), salary, true, "INCOME", TransactionSource.MANUAL));
        }

        // Bills: one payment per bill per month, on its due date once the day has reached it. The bill remembers the
        // month, so editing it (amount, day) or running the same days again records nothing more, and a bill that was
        // added after this month's due date waits for the next one. A bill with no memory of the month counts as paid
        // when the month has an expense of its category and amount, however it got there (a statement import, a
        // manual entry); each such expense settles one bill only.
        for (BillDue b : bills) {
            if (b.dueOn().isAfter(day) || (b.settledMonth() != null && !b.settledMonth().isBefore(month.atDay(1)))) {
                continue;
            }
            settledBills.add(b.id());
            Existing settled = expenses.stream()
                    .filter(e -> e.amount() == b.amount() && Objects.equals(e.categoryCode(), b.categoryCode()))
                    .findFirst().orElse(null);
            if (settled != null) {
                expenses.remove(settled);
            } else {
                missing.add(new Money(b.dueOn(), "Thanh toán " + b.name() + " tháng " + YearMonth.from(b.dueOn()).format(MONTH),
                        b.amount(), false, b.categoryCode(), TransactionSource.BILL));
            }
        }

        // Everyday spending: the same line on the same day is the same payment. Counted one by one, so a day with two
        // identical lines gets two, not one.
        for (Money m : pattern.livingOn(day)) {
            Existing same = expenses.stream()
                    .filter(e -> e.date().equals(m.date()) && e.amount() == m.amount()
                            && Objects.equals(e.description(), m.description()))
                    .findFirst().orElse(null);
            if (same != null) {
                expenses.remove(same);
            } else {
                missing.add(m);
            }
        }
        return new Plan(missing, settledBills);
    }
}
