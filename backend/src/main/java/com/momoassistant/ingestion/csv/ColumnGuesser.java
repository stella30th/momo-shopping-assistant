package com.momoassistant.ingestion.csv;

import java.util.List;

import com.momoassistant.inventory.domain.NameNormalizer;

/** Guesses the header row and which column is which from typical Vietnamese/English statement headers. */
public final class ColumnGuesser {

    private ColumnGuesser() {}

    public record Mapping(int headerRow, Integer dateColumn, Integer descriptionColumn, Integer amountColumn,
            Integer debitColumn, Integer creditColumn) {}

    private static final List<String> DATE = List.of("ngay giao dich", "ngay gd", "ngay", "thoi gian", "date", "transaction date", "posting date");
    private static final List<String> DESC = List.of("noi dung", "mo ta", "dien giai", "chi tiet", "ghi chu", "description", "details", "remark", "narrative",
            // MoMo statements: last, so a real "Nội dung" column still wins when both exist
            "loai giao dich");
    private static final List<String> DEBIT = List.of("ghi no", "so tien ghi no", "phat sinh no", "rut ra", "chi ra", "tien ra", "debit", "withdrawal", "money out");
    private static final List<String> CREDIT = List.of("ghi co", "so tien ghi co", "phat sinh co", "gui vao", "thu vao", "tien vao", "credit", "deposit", "money in");
    private static final List<String> AMOUNT = List.of("so tien", "so tien giao dich", "amount", "gia tri", "tien");

    public static Mapping guess(List<List<String>> rows) {
        int header = 0;
        int bestScore = -1;
        for (int r = 0; r < Math.min(rows.size(), 25); r++) {
            int score = 0;
            for (String cell : rows.get(r)) {
                String n = NameNormalizer.normalize(cell);
                if (matches(n, DATE) || matches(n, DESC) || matches(n, DEBIT) || matches(n, CREDIT) || matches(n, AMOUNT)) {
                    score++;
                }
            }
            if (score > bestScore) {
                bestScore = score;
                header = r;
            }
        }
        List<String> cells = rows.isEmpty() ? List.of() : rows.get(header);
        Integer date = find(cells, DATE);
        Integer desc = find(cells, DESC);
        Integer debit = find(cells, DEBIT);
        Integer credit = find(cells, CREDIT);
        Integer amount = debit != null && credit != null ? null : find(cells, AMOUNT);
        return new Mapping(header, date, desc, amount, amount == null ? debit : null, amount == null ? credit : null);
    }

    private static Integer find(List<String> cells, List<String> keys) {
        // exact matches first, then "contains"
        for (String key : keys) {
            for (int i = 0; i < cells.size(); i++) {
                if (NameNormalizer.normalize(cells.get(i)).equals(key)) {
                    return i;
                }
            }
        }
        for (String key : keys) {
            for (int i = 0; i < cells.size(); i++) {
                if (NameNormalizer.normalize(cells.get(i)).contains(key)) {
                    return i;
                }
            }
        }
        return null;
    }

    private static boolean matches(String normalized, List<String> keys) {
        return !normalized.isEmpty() && keys.stream().anyMatch(normalized::contains);
    }
}
