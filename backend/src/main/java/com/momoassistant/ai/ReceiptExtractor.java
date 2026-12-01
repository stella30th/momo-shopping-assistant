package com.momoassistant.ai;

import static java.util.Map.entry;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.momoassistant.ai.GeminiClient.Image;
import com.momoassistant.ai.GeminiClient.Text;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.JsonNode;

/** Reads a receipt photo or an e-commerce order screenshot into structured lines (spec §7). */
@Component
@RequiredArgsConstructor
public class ReceiptExtractor {

    public static final List<String> SIZE_UNITS = List.of("ml", "l", "g", "kg", "pcs");

    private final GeminiClient gemini;

    public record CategoryOption(String code, String name, boolean consumable) {}

    public record ExtractedLine(String name, String categoryCode, Integer quantity, Long unitPrice,
            BigDecimal sizeValue, String sizeUnit, LocalDate expiryDate, Integer suggestedCycleDays,
            String existingProduct) {}

    /**
     * @param taxAmount   VAT added on top of the item prices (null when prices already include it)
     * @param shippingFee shipping / service fees charged, before shipping vouchers
     * @param discounts   all order-level vouchers and discounts together, as a positive amount
     */
    public record ExtractedReceipt(String merchant, LocalDate purchasedOn, Long total, Long taxAmount,
            Long shippingFee, Long discounts, List<ExtractedLine> items, String rawJson) {

        public ExtractedReceipt withTotal(Long newTotal) {
            return new ExtractedReceipt(merchant, purchasedOn, newTotal, taxAmount, shippingFee, discounts, items,
                    rawJson);
        }
    }

    private static final String SYSTEM = """
            You read Vietnamese shopping receipts and e-commerce order screenshots (Shopee, TikTok Shop, Lazada, \
            supermarkets, convenience stores) and return the purchased items as JSON.
            Rules:
            - Amounts are Vietnamese dong as integers: "45.000" or "45,000" means 45000. Never invent prices.
            - One entry per purchased product. unit_price is the price paid for ONE unit after that line's own \
            discount; quantity is a whole number. For goods sold by weight, use quantity 1, unit_price = line \
            total and put the weight in size_value/size_unit. Example: "Ca chua Kg  0,376kg  34.500  12.972" → \
            quantity 1, unit_price 12972 (the line total, NOT the 34.500 price per kg), size 0.376 kg.
            - Skip lines that are not products: subtotal, total, VAT, change, payment method, shipping fee, \
            vouchers and order-level discounts.
            - name: the product name as printed, with obvious abbreviations expanded, keep brand and size.
            - size_value/size_unit: package size if visible in the name (650ml → 650 ml, 1.8L → 1.8 l, 500g, \
            3.6kg, 60 viên → 60 pcs), else null.
            - category_code: the best fitting code from the category list.
            - suggested_cycle_days: for consumables only, your estimate of how many days ONE unit lasts for one \
            person; null for food eaten immediately or non-consumables.
            - expiry_date: only if an expiry date is printed, else null.
            - existing_product: if the item is clearly the same product as one in the user's cupboard list \
            (same product, maybe written differently), return that cupboard name EXACTLY; otherwise null.
            - purchased_on: purchase date as yyyy-MM-dd; receipts print dd/MM/yy or dd/MM/yyyy. When the year is \
            not printed (e.g. "29 tháng 8"), use the most recent such date that is not after today. null if absent.
            - unit_price: copy the unit price exactly as printed, even when it is before VAT (VAT invoices \
            "hóa đơn GTGT" print pre-tax prices); the app spreads tax and fees itself.
            - total: the FINAL amount the customer paid, as printed: after VAT, shipping and vouchers \
            ("Tổng tiền thanh toán", "Tổng cộng tiền thanh toán", "Thành tiền sau thuế"). Never the pre-tax subtotal \
            ("Cộng tiền hàng", "Tiền trước thuế"). null if absent.
            - prices_include_vat: true when the item prices already include VAT, as on supermarket and \
            e-commerce receipts ("Bao gồm thuế GTGT", "Bao gom thue GTGT", "Giá bán (VAT)", "đã bao gồm VAT", or VAT \
            shown only as information under the total). false only when VAT is added on top of the item prices, \
            as on a VAT invoice where "Cộng tiền hàng" + "Tiền thuế GTGT" = "Tổng cộng tiền thanh toán".
            - tax_amount: the VAT amount in dong as printed ("Tiền thuế GTGT", "Thuế VAT"), not the rate. \
            null when the receipt shows no separate tax amount.
            - shipping_fee: shipping or service fees charged for the order ("Phí vận chuyển", "Vận chuyển"), \
            before any shipping voucher. null if none.
            - discounts: the sum of ALL order-level vouchers and discounts as a positive number (shop voucher, \
            platform voucher, shipping voucher, "Ưu đãi phí vận chuyển", "Phiếu giảm giá"). Not the per-item \
            discounts already reflected in unit_price. null if none.
            - tax_amount, shipping_fee and discounts must be copied from amounts PRINTED in the image. Never compute \
            them from the difference between the total and the items: when the breakdown is not visible (e.g. a \
            collapsed order summary), return null.
            - merchant: store or shop name, or null.
            """;

    /** @param images one photo, or several consecutive photos of the same long receipt (top to bottom) */
    public ExtractedReceipt extract(List<Image> images, List<CategoryOption> categories, List<String> cupboardNames,
            LocalDate today) {
        StringBuilder ctx = new StringBuilder();
        ctx.append("Today is ").append(today).append(".\n");
        if (images.size() > 1) {
            ctx.append("The ").append(images.size()).append(" images are consecutive photos of ONE long receipt, in ")
                    .append("order from top to bottom. Lines near the edges can appear in two photos: list every ")
                    .append("purchased line exactly once. The header (store, date) is usually in the first photo and ")
                    .append("the total in the last one.\n");
        }
        ctx.append("Categories (code: name):\n");
        for (CategoryOption c : categories) {
            ctx.append("- ").append(c.code()).append(": ").append(c.name())
                    .append(c.consumable() ? " (consumable)" : "").append('\n');
        }
        ctx.append("User's cupboard products:\n");
        if (cupboardNames.isEmpty()) {
            ctx.append("(empty)\n");
        }
        cupboardNames.stream().limit(300).forEach(n -> ctx.append("- ").append(n).append('\n'));

        List<GeminiClient.Part> parts = new ArrayList<>();
        parts.add(new Text(ctx.toString()));
        parts.addAll(images);
        JsonNode root = gemini.generateJson(SYSTEM, parts, schema(categories.stream().map(CategoryOption::code).toList()));

        List<ExtractedLine> lines = new ArrayList<>();
        for (JsonNode it : root.path("items")) {
            lines.add(new ExtractedLine(
                    text(it, "name"),
                    text(it, "category_code"),
                    integer(it, "quantity"),
                    longValue(it, "unit_price"),
                    decimal(it, "size_value"),
                    text(it, "size_unit"),
                    date(it, "expiry_date"),
                    integer(it, "suggested_cycle_days"),
                    text(it, "existing_product")));
        }
        // VAT already inside the prices must never be added again; only tax on top of the prices counts.
        Long addedTax = root.path("prices_include_vat").asBoolean(true) ? null : longValue(root, "tax_amount");
        return new ExtractedReceipt(text(root, "merchant"), date(root, "purchased_on"), longValue(root, "total"),
                addedTax, longValue(root, "shipping_fee"), longValue(root, "discounts"), lines,
                root.toString());
    }

    private static Map<String, Object> schema(List<String> categoryCodes) {
        var item = Schema.object(Schema.props(
                entry("name", Schema.string("Product name")),
                entry("category_code", Schema.enumOf(categoryCodes, "Category code")),
                entry("quantity", Schema.integer("Number of units")),
                entry("unit_price", Schema.integer("Price of one unit in VND")),
                entry("size_value", Schema.nullable(Schema.number("Package size value"))),
                entry("size_unit", Schema.nullable(Schema.enumOf(SIZE_UNITS, "Package size unit"))),
                entry("expiry_date", Schema.nullable(Schema.string("yyyy-MM-dd"))),
                entry("suggested_cycle_days", Schema.nullable(Schema.integer("Days one unit lasts"))),
                entry("existing_product", Schema.nullable(Schema.string("Exact cupboard product name")))));
        return Schema.object(Schema.props(
                entry("merchant", Schema.nullable(Schema.string("Store name"))),
                entry("purchased_on", Schema.nullable(Schema.string("yyyy-MM-dd"))),
                entry("total", Schema.nullable(Schema.integer("Final amount paid in VND"))),
                entry("prices_include_vat", Schema.bool("Item prices already include VAT")),
                entry("tax_amount", Schema.nullable(Schema.integer("VAT amount as printed, VND"))),
                entry("shipping_fee", Schema.nullable(Schema.integer("Shipping and service fees, VND"))),
                entry("discounts", Schema.nullable(Schema.integer("Sum of order-level vouchers, positive VND"))),
                entry("items", Schema.array(item))));
    }

    static String text(JsonNode node, String field) {
        JsonNode v = node.path(field);
        if (v.isNull() || v.isMissingNode()) {
            return null;
        }
        String s = v.asString().trim();
        return s.isEmpty() ? null : s;
    }

    static Integer integer(JsonNode node, String field) {
        JsonNode v = node.path(field);
        return v.isNumber() ? (int) Math.round(v.asDouble()) : null;
    }

    static Long longValue(JsonNode node, String field) {
        JsonNode v = node.path(field);
        return v.isNumber() ? Math.round(v.asDouble()) : null;
    }

    static BigDecimal decimal(JsonNode node, String field) {
        JsonNode v = node.path(field);
        return v.isNumber() ? v.decimalValue() : null;
    }

    static LocalDate date(JsonNode node, String field) {
        String s = text(node, field);
        if (s == null) {
            return null;
        }
        try {
            return LocalDate.parse(s.length() > 10 ? s.substring(0, 10) : s);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
