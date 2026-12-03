package com.momoassistant.transaction.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.momoassistant.category.domain.Category;
import com.momoassistant.category.service.CategoryService;
import com.momoassistant.common.time.AppClock;
import com.momoassistant.common.web.NotFoundException;
import com.momoassistant.transaction.domain.Transaction;
import com.momoassistant.transaction.domain.TransactionSource;
import com.momoassistant.transaction.domain.TransactionType;
import com.momoassistant.transaction.dto.TransactionDtos.CreateTransactionRequest;
import com.momoassistant.transaction.dto.TransactionDtos.MonthSummary;
import com.momoassistant.transaction.dto.TransactionDtos.MonthTotals;
import com.momoassistant.transaction.repository.TransactionRepository;
import com.momoassistant.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactions;
    private final CategoryService categories;
    private final UserRepository users;
    private final AppClock clock;

    @Transactional(readOnly = true)
    public List<Transaction> list(long userId, YearMonth month, String categoryCode) {
        List<Transaction> all = transactions.findByUserIdAndOccurredOnBetweenOrderByOccurredOnDescIdDesc(
                userId, month.atDay(1), month.atEndOfMonth());
        if (categoryCode == null || categoryCode.isBlank()) {
            return all;
        }
        return all.stream().filter(t -> t.getCategory().getCode().equals(categoryCode)).toList();
    }

    @Transactional
    public Transaction create(long userId, CreateTransactionRequest req) {
        return record(userId, req.type(), req.amount(), req.occurredOn(), categories.getByCode(req.categoryCode()),
                req.description(), TransactionSource.MANUAL, null);
    }

    /** Low-level write used by other modules (purchases, receipts, CSV, bills). */
    @Transactional
    public Transaction record(long userId, TransactionType type, long amount, LocalDate occurredOn, Category category,
            String description, TransactionSource source, Long receiptId) {
        return transactions.save(Transaction.builder()
                .userId(userId).type(type).amount(amount).occurredOn(occurredOn).category(category)
                .description(description).source(source).receiptId(receiptId)
                .build());
    }

    @Transactional
    public void delete(long userId, long id) {
        Transaction t = transactions.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy giao dịch"));
        transactions.delete(t);
    }

    @Transactional(readOnly = true)
    public MonthTotals monthTotals(long userId, YearMonth month) {
        LocalDate from = month.atDay(1);
        LocalDate to = month.atEndOfMonth();
        long income = transactions.sumAmount(userId, TransactionType.INCOME, from, to);
        long expense = transactions.sumAmount(userId, TransactionType.EXPENSE, from, to);
        return new MonthTotals(income, expense);
    }

    @Transactional(readOnly = true)
    public MonthSummary summary(long userId, YearMonth month) {
        LocalDate today = clock.today(userId);
        MonthTotals totals = monthTotals(userId, month);
        return new MonthSummary(month.toString(), totals.income(), totals.expense(), balance(userId, today), today);
    }

    /** Opening balance + all income − all expense up to and including {@code asOf}. */
    @Transactional(readOnly = true)
    public long balance(long userId, LocalDate asOf) {
        long opening = users.findById(userId).map(u -> u.getOpeningBalance()).orElse(0L);
        return opening
                + transactions.sumAmountUntil(userId, TransactionType.INCOME, asOf)
                - transactions.sumAmountUntil(userId, TransactionType.EXPENSE, asOf);
    }
}
