package com.momoassistant.ai;

import static java.util.Map.entry;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.momoassistant.ai.GeminiClient.Text;
import com.momoassistant.common.web.BusinessException;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.JsonNode;

/**
 * Turns computed facts into 2–4 sentences of Vietnamese advice (spec 7). The AI never invents numbers:
 * an answer containing a number that is not in the facts is rejected, and callers fall back to a template.
 */
@Component
@RequiredArgsConstructor
public class AdviceWriter {

    private static final Logger log = LoggerFactory.getLogger(AdviceWriter.class);
    private static final int CACHE_SIZE = 200;

    private final GeminiClient gemini;

    /** Answers are cached by input, so replaying the same demo step does not call the AI again. */
    private final Map<String, String> cache = Collections.synchronizedMap(new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
            return size() > CACHE_SIZE;
        }
    });

    private static final String SYSTEM = """
            Bạn là trợ lý tài chính cá nhân thân thiện, nói tiếng Việt, xưng "bạn".
            Viết đoạn tư vấn ngắn (2 đến 4 câu, tối đa 80 từ) CHỈ dựa trên FACTS (JSON) được cung cấp.
            Quy tắc bắt buộc:
            - Không bịa hay tính thêm bất kỳ con số nào. Chỉ dùng lại số có trong FACTS.
            - Số tiền viết đầy đủ theo kiểu 450.000đ, không viết tắt "triệu" hay "k".
            - Mọi con số (ngày, phần trăm, số tiền) viết bằng chữ số như 19 ngày, không viết bằng chữ như "mười chín".
            - Không dùng số thứ tự, gạch đầu dòng hay markdown.
            """;

    private static final Map<String, Object> SCHEMA = Schema.object(Schema.props(
            entry("text", Schema.string("Đoạn tư vấn tiếng Việt, tối đa 80 từ"))));

    /**
     * @param instruction what to write about (one sentence)
     * @param factsJson   the computed facts; the only source of numbers
     * @return the advice, or empty when the AI is off, failed, or broke the number rule
     */
    public Optional<String> write(String instruction, String factsJson) {
        if (!gemini.isConfigured()) {
            return Optional.empty();
        }
        String key = instruction + "\n" + factsJson;
        String cached = cache.get(key);
        if (cached != null) {
            return Optional.of(cached);
        }
        try {
            JsonNode root = gemini.generateJson(SYSTEM,
                    List.of(new Text(instruction + "\n\nFACTS:\n" + factsJson)), SCHEMA);
            String text = root.path("text").asString("").trim();
            if (text.isEmpty()) {
                return Optional.empty();
            }
            if (!NumberGuard.onlyKnownNumbers(text, factsJson)) {
                log.warn("AI advice rejected: it contains a number that is not in the facts");
                return Optional.empty();
            }
            cache.put(key, text);
            return Optional.of(text);
        } catch (BusinessException e) {
            log.warn("AI advice unavailable: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
