package com.momoassistant.demo.persona;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.momoassistant.ingestion.csv.CsvReader;
import com.momoassistant.transaction.domain.TransactionSource;

/**
 * The sample persona "Linh" read from the CSV files in {@code resources/demo} (copies of docs/samples/persona).
 * Pure parsing, no Spring: everything here is input data. Nothing is computed ahead of time, so cycles,
 * forecasts and plans all come out of the real algorithms when the data is loaded.
 *
 * <p>Quirks of the sample files, handled here:
 * <ul>
 *   <li>The bank statement writes small debits in thousands ("400" = 400.000đ), so amounts are taken from the
 *       change of the running balance instead.</li>
 *   <li>The statement uses d/M/yyyy dates (with a time of day that is ignored), the shopping history uses M/d/yyyy.</li>
 *   <li>Statement rows of cupboard items and clothes ({@code purchaseCategories}) are the same payments as the
 *       shopping history lines, which carry the product details; they are loaded from the shopping history only.</li>
 * </ul>
 */
public final class PersonaData {

    /** The app date the demo starts on (PERSONA_LINH.md): rent is 3 days away, two items run out in 3 days. */
    public static final LocalDate TODAY = LocalDate.of(2026, 12, 2);

    private static final DateTimeFormatter STATEMENT_DATE = DateTimeFormatter.ofPattern("d/M/yyyy", Locale.ROOT);
    private static final DateTimeFormatter SHOP_DATE = DateTimeFormatter.ofPattern("M/d/yyyy", Locale.ROOT);

    /** An income or an everyday expense from the statement. */
    public record Money(LocalDate date, String description, long amount, boolean income, String categoryCode,
            TransactionSource source) {}

    /** One line of the shopping history. */
    public record Purchase(String id, LocalDate date, String merchant, TransactionSource source, String name,
            String categoryCode, boolean consumable, int quantity, long unitPrice, BigDecimal sizeValue,
            String sizeUnit, LocalDate expiryDate, Integer suggestedCycleDays, boolean inStatement) {}

    public record Bill(String name, String categoryCode, long amount, int dayOfMonth, boolean active) {}

    public record BudgetLimit(YearMonth month, String categoryCode, long limit) {}

    private final long openingBalance;
    private final List<Money> money;
    private final List<Purchase> purchases;
    private final List<Bill> bills;
    private final List<BudgetLimit> budgets;

    private PersonaData(long openingBalance, List<Money> money, List<Purchase> purchases, List<Bill> bills,
            List<BudgetLimit> budgets) {
        this.openingBalance = openingBalance;
        this.money = money;
        this.purchases = purchases;
        this.bills = bills;
        this.budgets = budgets;
    }

    public long openingBalance() {
        return openingBalance;
    }

    /** Incomes, bills and everyday spending, oldest first. */
    public List<Money> money() {
        return money;
    }

    /** Oldest first, so cycles are learned in the order the purchases really happened. */
    public List<Purchase> purchases() {
        return purchases;
    }

    public List<Bill> bills() {
        return bills;
    }

    public List<BudgetLimit> budgets() {
        return budgets;
    }

    // ---------------------------------------------------------------- loading

    public static PersonaData load() {
        List<List<String>> statement = rows("linh_transaction_history.csv");
        List<Purchase> purchases = purchases(rows("linh_shopping_history.csv"));

        Set<String> purchaseCategories = new HashSet<>();
        purchases.stream().filter(Purchase::inStatement).forEach(p -> purchaseCategories.add(p.categoryCode()));

        long opening = 0;
        long previous = 0;
        boolean first = true;
        List<Money> money = new ArrayList<>();
        for (List<String> r : statement) {
            long balance = digits(r.get(6));
            if (first) {
                if (r.get(5).isBlank()) {
                    throw new IllegalStateException("The statement must start with a credit to derive the opening balance");
                }
                opening = balance - digits(r.get(5));
                previous = opening;
                first = false;
            }
            long amount = Math.abs(balance - previous); // see class comment: debits are not reliable
            previous = balance;
            String category = r.get(7);
            if (purchaseCategories.contains(category)) {
                continue; // loaded from the shopping history, with its product details
            }
            boolean income = !r.get(5).isBlank();
            money.add(new Money(LocalDate.parse(r.get(1).split(" ")[0], STATEMENT_DATE), r.get(3), amount,
                    income, category, TransactionSource.valueOf(r.get(8))));
        }
        money.sort(Comparator.comparing(Money::date));

        return new PersonaData(opening, List.copyOf(money), purchases, bills(rows("linh_recurring_bills.csv")),
                budgets(rows("linh_budgets.csv")));
    }

    private static List<Purchase> purchases(List<List<String>> rows) {
        List<Purchase> list = new ArrayList<>();
        for (List<String> r : rows) {
            list.add(new Purchase(r.get(0), LocalDate.parse(r.get(1), SHOP_DATE), r.get(2),
                    TransactionSource.valueOf(r.get(3)), r.get(5), r.get(7), Boolean.parseBoolean(r.get(8)),
                    Integer.parseInt(r.get(9)), digits(r.get(10)),
                    r.get(12).isBlank() ? null : new BigDecimal(r.get(12)),
                    r.get(13).isBlank() ? null : r.get(13).toLowerCase(Locale.ROOT),
                    r.get(14).isBlank() ? null : LocalDate.parse(r.get(14), SHOP_DATE),
                    r.get(16).isBlank() ? null : Integer.valueOf(r.get(16)),
                    Boolean.parseBoolean(r.get(25))));
        }
        list.sort(Comparator.comparing(Purchase::date));
        return List.copyOf(list);
    }

    private static List<Bill> bills(List<List<String>> rows) {
        return rows.stream()
                .map(r -> new Bill(r.get(1), r.get(2), digits(r.get(3)), Integer.parseInt(r.get(4)),
                        Boolean.parseBoolean(r.get(5))))
                .toList();
    }

    private static List<BudgetLimit> budgets(List<List<String>> rows) {
        return rows.stream()
                .map(r -> new BudgetLimit(YearMonth.from(LocalDate.parse(r.get(0))), r.get(1), digits(r.get(3))))
                .toList();
    }

    /** Data rows of a CSV in {@code resources/demo}, header removed. */
    private static List<List<String>> rows(String file) {
        try (InputStream in = PersonaData.class.getResourceAsStream("/demo/" + file)) {
            if (in == null) {
                throw new IllegalStateException("Missing demo data file: " + file);
            }
            String text = CsvReader.decode(in.readAllBytes());
            List<List<String>> all = CsvReader.parse(text, ',');
            return all.subList(1, all.size());
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read demo data file " + file, e);
        }
    }

    /** "15.000.000" or "350000" → 15000000. */
    private static long digits(String s) {
        return Long.parseLong(s.replaceAll("[^0-9]", ""));
    }
}
