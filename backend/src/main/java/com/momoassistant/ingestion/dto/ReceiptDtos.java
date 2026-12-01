package com.momoassistant.ingestion.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class ReceiptDtos {

    private ReceiptDtos() {}

    /**
     * One line proposed by the AI, ready for the review screen.
     *
     * @param rawName            name as printed on the receipt
     * @param name               name to save (the existing product's name when matched)
     * @param matchedProductId   existing cupboard product this line is a repeat purchase of
     * @param originalUnitPrice  price as printed when tax/fees were spread into the line, else null
     */
    public record DraftLine(String rawName, String name, String categoryCode, int quantity, long unitPrice,
            BigDecimal sizeValue, String sizeUnit, LocalDate expiryDate, Integer suggestedCycleDays,
            Long matchedProductId, String matchedProductName, Integer matchedCycleDays, Long originalUnitPrice) {}

    public enum Warning {
        /** AI could not read the image; the user fills the form manually. */
        AI_FAILED,
        /** Sum of lines differs from the printed total by too much to adjust automatically (missed lines?). */
        TOTAL_MISMATCH,
        /** No purchase date found; today's date was used. */
        DATE_MISSING,
        /** The date read was in the future (year not printed); the same day one year earlier was used. */
        DATE_YEAR_GUESSED,
        /** Lines read twice where photos of one receipt overlap were dropped (the printed total proved it). */
        OVERLAP_REMOVED,
        /** Nothing that looks like a purchased item was found. */
        NO_ITEMS,
        /** A saved receipt has the same date and total: probably the same receipt scanned again. */
        POSSIBLE_DUPLICATE
    }

    /** Tax, shipping or vouchers spread into line prices so the lines add up to the amount paid. */
    public record PriceAdjustment(long linesTotalBefore, long difference, Integer vatPercent) {}

    /** A bank/e-wallet statement row (imported from CSV) that is probably this same payment. */
    public record BankMatch(long transactionId, LocalDate occurredOn, long amount, String description) {}

    /** An already saved receipt that looks identical. */
    public record DuplicateReceipt(long receiptId, LocalDate purchasedOn, String merchant) {}

    public record ReceiptDraft(long receiptId, String merchant, LocalDate purchasedOn, Long total, long linesTotal,
            List<DraftLine> items, List<Warning> warnings, PriceAdjustment adjustment, BankMatch bankMatch,
            DuplicateReceipt duplicateOf) {

        public ReceiptDraft with(BankMatch match, DuplicateReceipt dup) {
            List<Warning> w = warnings;
            if (dup != null) {
                w = new java.util.ArrayList<>(warnings);
                w.add(Warning.POSSIBLE_DUPLICATE);
            }
            return new ReceiptDraft(receiptId, merchant, purchasedOn, total, linesTotal, items, w, adjustment, match, dup);
        }
    }
}
