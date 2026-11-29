package com.momoassistant.ai;

import static java.util.Map.entry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.springframework.stereotype.Component;

import com.momoassistant.ai.GeminiClient.Text;
import com.momoassistant.ai.ReceiptExtractor.CategoryOption;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.JsonNode;

/** Assigns spending categories to bank-statement descriptions in one batch call. */
@Component
@RequiredArgsConstructor
public class TransactionCategorizer {

    public static final int MAX_BATCH = 150;

    private final GeminiClient gemini;

    private static final String SYSTEM = """
            You categorize Vietnamese bank and e-wallet statement lines (expenses).
            For each numbered description return the best category code from the list.
            Hints: Grab/Be/Xanh SM/xang → TRANSPORT; dien/nuoc/internet/cuoc dien thoai → BILLS; \
            Shopee/Lazada/Tiki/TikTok Shop → SHOPPING unless clearly groceries; cafe/Highlands/Phuc Long → BEVERAGE; \
            supermarket (Coopmart, WinMart, Bach Hoa Xanh) → GROCERY; restaurants/food delivery → FOOD; \
            rent → HOUSING; cinema/Netflix/Spotify/games → ENTERTAINMENT; pharmacy/hospital/gym → HEALTH.
            Use OTHER when unsure (e.g. transfers to a person with no hint).
            """;

    /** Returns one category code per description (same order); null entries where the AI gave none. */
    public List<String> categorize(List<String> descriptions, List<CategoryOption> categories) {
        List<String> codes = categories.stream().map(CategoryOption::code).toList();
        StringBuilder prompt = new StringBuilder("Categories (code: name):\n");
        categories.forEach(c -> prompt.append("- ").append(c.code()).append(": ").append(c.name()).append('\n'));
        prompt.append("\nDescriptions:\n");
        for (int i = 0; i < descriptions.size(); i++) {
            prompt.append(i).append(". ").append(descriptions.get(i) == null ? "" : descriptions.get(i)).append('\n');
        }
        var schema = Schema.object(Schema.props(entry("items", Schema.array(Schema.object(Schema.props(
                entry("index", Schema.integer("Description number")),
                entry("category_code", Schema.enumOf(codes, "Category code"))))))));

        JsonNode root = gemini.generateJson(SYSTEM, List.of(new Text(prompt.toString())), schema);
        String[] result = new String[descriptions.size()];
        for (JsonNode it : root.path("items")) {
            int idx = it.path("index").asInt(-1);
            String code = it.path("category_code").asString("");
            if (idx >= 0 && idx < result.length && codes.contains(code)) {
                result[idx] = code;
            }
        }
        return new ArrayList<>(Arrays.asList(result));
    }
}
