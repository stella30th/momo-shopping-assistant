package com.momoassistant.ingestion.dto;

import java.time.LocalDate;
import java.util.List;

import com.momoassistant.transaction.domain.TransactionType;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class CsvDtos {

    private CsvDtos() {}

    public enum AmountSign {
        /** Single amount column: negative = money out (most e-wallets). */
        NEGATIVE_IS_EXPENSE,
        /** Single amount column holding only spending (all positive). */
        ALL_EXPENSE
    }

    public record ColumnMapping(
            @NotNull Integer dateColumn,
            Integer descriptionColumn,
            Integer amountColumn,
            Integer debitColumn,
            Integer creditColumn,
            AmountSign amountSign) {}

    public record CsvPreview(char delimiter, int headerRow, List<List<String>> rows, ColumnMapping suggested) {}

    public record NormalizeRequest(
            @NotEmpty @Size(max = 1000) List<List<String>> rows,
            @NotNull @Valid ColumnMapping mapping) {}

    /** @param error non-null when the row cannot be imported (bad date/amount); such rows are skipped */
    public record NormalizedRow(int index, LocalDate occurredOn, TransactionType type, Long amount, String description,
            String categoryCode, boolean duplicate, String error) {}

    public record NormalizeResult(List<NormalizedRow> rows, boolean aiCategorized) {}

    public record ImportRow(
            @NotNull LocalDate occurredOn,
            @NotNull TransactionType type,
            @Positive long amount,
            @Size(max = 300) String description,
            @NotBlank String categoryCode) {}

    public record ConfirmRequest(@NotEmpty @Size(max = 1000) List<@Valid ImportRow> rows) {}

    public record ImportResult(int imported, int skippedDuplicates, long totalIncome, long totalExpense) {}
}
