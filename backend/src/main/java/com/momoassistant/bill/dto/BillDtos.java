package com.momoassistant.bill.dto;

import java.time.LocalDate;

import com.momoassistant.bill.domain.RecurringBill;
import com.momoassistant.common.money.Vnd;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class BillDtos {

    private BillDtos() {}

    public record BillRequest(
            @NotBlank @Size(max = 100) String name,
            @Positive(message = Vnd.MSG_POSITIVE) @Max(value = Vnd.MAX_AMOUNT, message = Vnd.MSG_MAX) long amount,
            @Min(1) @Max(31) int dayOfMonth,
            @NotBlank String categoryCode,
            Boolean active) {}

    public record BillDto(long id, String name, long amount, int dayOfMonth, String categoryCode,
            String categoryName, boolean active, LocalDate nextDueOn) {

        public static BillDto of(RecurringBill b, LocalDate nextDueOn) {
            return new BillDto(b.getId(), b.getName(), b.getAmount(), b.getDayOfMonth(),
                    b.getCategory().getCode(), b.getCategory().getName(), b.isActive(), nextDueOn);
        }
    }
}
