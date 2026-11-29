package com.momoassistant.ingestion.csv;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parses amounts and dates the way Vietnamese bank/e-wallet statements write them. Pure. */
public final class CsvValues {

    private CsvValues() {}

    private static final List<DateTimeFormatter> DATE_FORMATS = List.of(
            DateTimeFormatter.ofPattern("d/M/uuuu"),
            DateTimeFormatter.ofPattern("d-M-uuuu"),
            DateTimeFormatter.ofPattern("d.M.uuuu"),
            DateTimeFormatter.ofPattern("uuuu-M-d"),
            DateTimeFormatter.ofPattern("uuuu/M/d"),
            DateTimeFormatter.ofPattern("d/M/uu"));

    private static final Pattern DATE_TOKEN = Pattern.compile("\\d{1,4}[/.\\-]\\d{1,2}[/.\\-]\\d{2,4}");

    /**
     * Returns whole VND, signed. Handles "1.500.000", "1,500,000.00", "-250000", "(250,000)",
     * "+1 500 000 VND". Returns null when there is no number.
     */
    public static Long parseAmount(String raw) {
        if (raw == null) {
            return null;
        }
        String s = raw.trim();
        if (s.isEmpty()) {
            return null;
        }
        boolean negative = s.startsWith("-") || s.endsWith("-") || (s.startsWith("(") && s.endsWith(")"));
        s = s.replaceAll("[^0-9.,]", "");
        if (s.isEmpty() || !s.matches(".*\\d.*")) {
            return null;
        }
        int lastDot = s.lastIndexOf('.');
        int lastComma = s.lastIndexOf(',');
        String normalized;
        if (lastDot >= 0 && lastComma >= 0) {
            char decimal = lastDot > lastComma ? '.' : ',';
            char thousands = decimal == '.' ? ',' : '.';
            normalized = s.replace(String.valueOf(thousands), "").replace(decimal, '.');
        } else if (lastDot >= 0 || lastComma >= 0) {
            char sep = lastDot >= 0 ? '.' : ',';
            long count = s.chars().filter(ch -> ch == sep).count();
            int after = s.length() - s.lastIndexOf(sep) - 1;
            boolean thousands = count > 1 || after == 3;
            normalized = thousands ? s.replace(String.valueOf(sep), "") : s.replace(sep, '.');
        } else {
            normalized = s;
        }
        try {
            long value = new BigDecimal(normalized).setScale(0, RoundingMode.HALF_UP).longValueExact();
            return negative ? -value : value;
        } catch (NumberFormatException | ArithmeticException e) {
            return null;
        }
    }

    /** Finds the first date in the cell (time part ignored). Day-first, as in Vietnam. */
    public static LocalDate parseDate(String raw) {
        if (raw == null) {
            return null;
        }
        Matcher m = DATE_TOKEN.matcher(raw);
        if (!m.find()) {
            return null;
        }
        String token = m.group();
        for (DateTimeFormatter f : DATE_FORMATS) {
            try {
                return LocalDate.parse(token, f);
            } catch (DateTimeParseException ignored) {
                // try next
            }
        }
        return null;
    }
}
