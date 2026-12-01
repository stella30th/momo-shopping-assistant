package com.momoassistant.ingestion.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.momoassistant.ingestion.domain.PaymentMatching.Payment;

class PaymentMatchingTest {

    private static final LocalDate D = LocalDate.of(2026, 10, 10);

    @Test
    void hasakiStatementRowMatchesScannedReceipt() {
        // Bank: "Thanh toán cho CÔNG TY CP HASAKI" −793.000 posted next day; receipt lines sum 792.999 after rounding.
        var pairs = PaymentMatching.pair(List.of(new Payment(0, D.plusDays(1), 793_000)),
                List.of(new Payment(42, D, 792_999)));
        assertEquals(Map.of(0L, 42L), pairs);
    }

    @Test
    void sameProductBoughtTwiceIsTwoPaymentsNotADuplicate() {
        // Two receipts for the same shampoo, two bank rows: each row pairs with its own receipt, none left over.
        var receipts = List.of(new Payment(1, D, 159_000), new Payment(2, D.plusDays(20), 159_000));
        var rows = List.of(new Payment(10, D, 159_000), new Payment(11, D.plusDays(20), 159_000),
                new Payment(12, D.plusDays(40), 159_000));
        var pairs = PaymentMatching.pair(rows, receipts);
        assertEquals(Map.of(10L, 1L, 11L, 2L), pairs); // third purchase has no receipt → imported normally
    }

    @Test
    void oneReceiptCoversOnlyOneStatementRow() {
        var pairs = PaymentMatching.pair(List.of(new Payment(10, D, 100_000), new Payment(11, D, 100_000)),
                List.of(new Payment(1, D, 100_000)));
        assertEquals(1, pairs.size());
    }

    @Test
    void outsideWindowOrDifferentAmountDoesNotMatch() {
        assertTrue(PaymentMatching.pair(List.of(new Payment(10, D.plusDays(4), 100_000)),
                List.of(new Payment(1, D, 100_000))).isEmpty());
        assertTrue(PaymentMatching.pair(List.of(new Payment(10, D, 102_000)),
                List.of(new Payment(1, D, 100_000))).isEmpty());
    }
}
