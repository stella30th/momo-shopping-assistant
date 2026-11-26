package com.momoassistant.common.time;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

import com.momoassistant.common.web.BusinessException;

public final class Months {

    private Months() {}

    /** Parses "yyyy-MM"; falls back to the month of {@code today} when blank. */
    public static YearMonth parseOr(String value, LocalDate today) {
        if (value == null || value.isBlank()) {
            return YearMonth.from(today);
        }
        try {
            return YearMonth.parse(value);
        } catch (DateTimeParseException e) {
            throw new BusinessException("INVALID_MONTH", "Tháng phải có dạng yyyy-MM");
        }
    }
}
