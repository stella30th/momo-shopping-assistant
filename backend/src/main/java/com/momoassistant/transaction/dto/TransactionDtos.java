package com.momoassistant.transaction.dto;

import java.time.LocalDate;

import com.momoassistant.common.money.Vnd;
import com.momoassistant.transaction.domain.Transaction;
import com.momoassistant.transaction.domain.TransactionSource;
import com.momoassistant.transaction.domain.TransactionType;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class TransactionDtos {

    private TransactionDtos() {}

    public record CreateTransactionRequest(
            @NotNull TransactionType type,
            @Positive(message = Vnd.MSG_POSITIVE) @Max(value = Vnd.MAX_AMOUNT, message = Vnd.MSG_MAX) long amount,
            @NotNull LocalDate occurredOn,
            @NotBlank String categoryCode,
            @Size(max = 300) String description) {}

    public record TransactionDto(long id, TransactionType type, long amount, LocalDate occurredOn,
            String categoryCode, String categoryName, String description, TransactionSource source) {

        public static TransactionDto of(Transaction t) {
            return new TransactionDto(t.getId(), t.getType(), t.getAmount(), t.getOccurredOn(),
                    t.getCategory().getCode(), t.getCategory().getName(), t.getDescription(), t.getSource());
        }
    }

    /** Month income and expense totals without running-balance aggregation. */
    public record MonthTotals(long income, long expense) {}

    /** Month totals plus the running balance as of "today" (AppClock). */
    public record MonthSummary(String month, long income, long expense, long balance, LocalDate today) {}
}
