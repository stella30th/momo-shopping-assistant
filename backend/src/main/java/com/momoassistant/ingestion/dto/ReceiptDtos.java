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
     */
    public record DraftLine(String rawName, String name, String categoryCode, int quantity, long unitPrice,
            BigDecimal sizeValue, String sizeUnit, LocalDate expiryDate, Integer suggestedCycleDays,
            Long matchedProductId, String matchedProductName, Integer matchedCycleDays) {}

    public enum Warning {
        /** AI could not read the image; the user fills the form manually. */
        AI_FAILED,
        /** Sum of lines differs from the printed total (discounts, shipping, missed lines). */
        TOTAL_MISMATCH,
        /** No purchase date found; today's date was used. */
        DATE_MISSING,
        /** Nothing that looks like a purchased item was found. */
        NO_ITEMS
    }

    public record ReceiptDraft(long receiptId, String merchant, LocalDate purchasedOn, Long total, long linesTotal,
            List<DraftLine> items, List<Warning> warnings) {}
}
