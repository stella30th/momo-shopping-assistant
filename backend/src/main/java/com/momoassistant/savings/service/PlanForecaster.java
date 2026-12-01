package com.momoassistant.savings.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToLongFunction;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.momoassistant.bill.domain.RecurringBill;
import com.momoassistant.bill.repository.RecurringBillRepository;
import com.momoassistant.inventory.domain.InventoryItem;
import com.momoassistant.inventory.domain.ItemStatus;
import com.momoassistant.inventory.repository.InventoryItemRepository;
import com.momoassistant.savings.domain.ReorderForecast;
import com.momoassistant.savings.domain.ReorderForecast.Reorder;
import com.momoassistant.savings.domain.ReorderForecast.Stock;
import com.momoassistant.savings.domain.SavingsAllocator.MonthInput;
import com.momoassistant.transaction.domain.TransactionType;
import com.momoassistant.transaction.repository.TransactionRepository;

import lombok.RequiredArgsConstructor;

/** Gathers the user's data into monthly forecast inputs (spec 6.4 + 6.5). */
@Component
@RequiredArgsConstructor
public class PlanForecaster {

    /** Income and living costs are averaged over this many complete months. */
    static final int HISTORY_MONTHS = 3;

    private final TransactionRepository transactions;
    private final RecurringBillRepository bills;
    private final InventoryItemRepository items;

    public record MonthForecast(MonthInput input, List<Reorder> reorders) {}

    /** Forecast for every month in {@code [first, last]}, using history before {@code today}'s month. */
    @Transactional(readOnly = true)
    public List<MonthForecast> forecast(long userId, LocalDate today, YearMonth first, YearMonth last) {
        YearMonth current = YearMonth.from(today);
        int history = historyMonths(userId, current);
        long income = average(history, current, m -> transactions.sumAmount(userId, TransactionType.INCOME,
                m.atDay(1), m.atEndOfMonth()));
        long living = average(history, current, m -> transactions.sumLivingExpense(userId, m.atDay(1), m.atEndOfMonth()));
        long fixed = bills.findByUserIdAndActiveTrue(userId).stream().mapToLong(RecurringBill::getAmount).sum();

        Map<YearMonth, List<Reorder>> reorders = ReorderForecast.forecast(stock(userId), today, first, last);
        List<MonthForecast> result = new ArrayList<>();
        reorders.forEach((m, list) -> result.add(
                new MonthForecast(new MonthInput(m, income, fixed, living, ReorderForecast.total(list)), list)));
        return result;
    }

    /** One entry per product in stock: when the newest unit runs out, at the last price paid. */
    private List<Stock> stock(long userId) {
        Map<Long, Stock> byProduct = new LinkedHashMap<>();
        for (InventoryItem i : items.findByUserIdAndStatusOrderByPredictedRunoutOnAsc(userId, ItemStatus.ACTIVE)) {
            var p = i.getProduct();
            long price = p.getLastUnitPrice() != null ? p.getLastUnitPrice() : i.getUnitPrice();
            Stock s = new Stock(p.getId(), p.getName(), i.effectiveEndDate(), p.getCycleDays(), price);
            byProduct.merge(p.getId(), s, (a, b) -> a.nextNeed().isAfter(b.nextNeed()) ? a : b);
        }
        return List.copyOf(byProduct.values());
    }

    /**
     * Complete months of history available (up to 3), so a new user is not averaged over empty months.
     * 0 means all data is from the current month, which is then used as the sample.
     */
    private int historyMonths(long userId, YearMonth current) {
        return transactions.firstTransactionDate(userId)
                .map(first -> (int) Math.min(HISTORY_MONTHS, YearMonth.from(first).until(current, ChronoUnit.MONTHS)))
                .orElse(0);
    }

    private static long average(int months, YearMonth current, ToLongFunction<YearMonth> perMonth) {
        if (months <= 0) {
            return perMonth.applyAsLong(current);
        }
        long sum = 0;
        for (int k = 1; k <= months; k++) {
            sum += perMonth.applyAsLong(current.minusMonths(k));
        }
        return sum / months;
    }
}
