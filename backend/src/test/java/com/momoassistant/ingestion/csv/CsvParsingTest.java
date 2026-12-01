package com.momoassistant.ingestion.csv;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

class CsvParsingTest {

    @Test
    void parsesQuotedCellsAndDetectsSemicolon() {
        String text = "Ngày;Nội dung;Số tiền\n01/11/2026;\"Grab; chuyến \"\"sáng\"\"\";-45.000\n\n02/11/2026;Lương;15.000.000\n";
        char d = CsvReader.detectDelimiter(text);
        assertEquals(';', d);
        List<List<String>> rows = CsvReader.parse(text, d);
        assertEquals(3, rows.size());
        assertEquals("Grab; chuyến \"sáng\"", rows.get(1).get(1));
    }

    @Test
    void decodesUtf8WithBom() {
        byte[] body = "Ngày,Số tiền".getBytes(StandardCharsets.UTF_8);
        byte[] withBom = new byte[body.length + 3];
        withBom[0] = (byte) 0xEF;
        withBom[1] = (byte) 0xBB;
        withBom[2] = (byte) 0xBF;
        System.arraycopy(body, 0, withBom, 3, body.length);
        assertEquals("Ngày,Số tiền", CsvReader.decode(withBom));
    }

    @Test
    void parsesVietnameseAndEnglishAmounts() {
        assertEquals(1_500_000L, CsvValues.parseAmount("1.500.000"));
        assertEquals(1_500_000L, CsvValues.parseAmount("1,500,000.00"));
        assertEquals(1_500_000L, CsvValues.parseAmount("1.500.000,00"));
        assertEquals(-45_000L, CsvValues.parseAmount("-45,000"));
        assertEquals(-250_000L, CsvValues.parseAmount("(250.000)"));
        assertEquals(1_500_000L, CsvValues.parseAmount("+1 500 000 VND"));
        assertEquals(12L, CsvValues.parseAmount("12,4"));
        assertNull(CsvValues.parseAmount(""));
        assertNull(CsvValues.parseAmount("abc"));
    }

    @Test
    void parsesDayFirstDates() {
        assertEquals(LocalDate.of(2026, 11, 3), CsvValues.parseDate("03/11/2026 14:22:01"));
        assertEquals(LocalDate.of(2026, 11, 3), CsvValues.parseDate("3-11-2026"));
        assertEquals(LocalDate.of(2026, 11, 3), CsvValues.parseDate("2026-11-03"));
        assertEquals(LocalDate.of(2026, 11, 3), CsvValues.parseDate("03/11/26"));
        assertNull(CsvValues.parseDate("hôm qua"));
    }

    @Test
    void guessesHeaderAndDebitCreditColumns() {
        List<List<String>> rows = List.of(
                List.of("SAO KÊ TÀI KHOẢN"),
                List.of("Từ ngày 01/11/2026 đến 30/11/2026"),
                List.of("STT", "Ngày giao dịch", "Số tiền ghi nợ", "Số tiền ghi có", "Số dư", "Nội dung"),
                List.of("1", "01/11/2026", "45.000", "", "1.000.000", "GRAB"));
        var m = ColumnGuesser.guess(rows);
        assertEquals(2, m.headerRow());
        assertEquals(1, m.dateColumn());
        assertEquals(5, m.descriptionColumn());
        assertEquals(2, m.debitColumn());
        assertEquals(3, m.creditColumn());
        assertNull(m.amountColumn());
    }

    @Test
    void guessesSingleAmountColumn() {
        var m = ColumnGuesser.guess(List.of(List.of("Date", "Description", "Amount")));
        assertEquals(0, m.dateColumn());
        assertEquals(1, m.descriptionColumn());
        assertEquals(2, m.amountColumn());
    }

    @Test
    void momoLoaiGiaoDichIsTheDescription() {
        var m = ColumnGuesser.guess(List.of(List.of("Ngày giao dịch", "Loại giao dịch", "Số tiền")));
        assertEquals(0, m.dateColumn());
        assertEquals(1, m.descriptionColumn());
        assertEquals(2, m.amountColumn());
    }

    @Test
    void mbVietnameseOnlyHeader() {
        var m = ColumnGuesser.guess(List.of(List.of(
                "Ngày giao dịch", "Ngày hạch toán", "Số bút toán", "Phát sinh nợ", "Phát sinh có", "Số dư lũy kế", "Nội dung")));
        assertEquals(0, m.dateColumn());
        assertEquals(6, m.descriptionColumn());
        assertEquals(3, m.debitColumn());
        assertEquals(4, m.creditColumn());
    }

    @Test
    void noiDungStillWinsOverLoaiGiaoDich() {
        var m = ColumnGuesser.guess(List.of(List.of("Ngày", "Loại giao dịch", "Nội dung", "Số tiền")));
        assertEquals(2, m.descriptionColumn());
    }
}
