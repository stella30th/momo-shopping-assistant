package com.momoassistant.ai;

import java.net.http.HttpClient;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.momoassistant.common.config.AppProperties;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Thin client for Gemini generateContent with JSON output.
 * Tries the primary model, then each fallback model on overload / rate limit / timeout.
 * This is the only class that talks to the AI provider.
 */
@Component
public class GeminiClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);

    private final AppProperties.Ai props;
    private final JsonMapper json;
    private final RestClient http;

    public GeminiClient(AppProperties appProps, JsonMapper json) {
        this.props = appProps.ai();
        this.json = json;
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(props.timeout()).build());
        factory.setReadTimeout(props.timeout());
        this.http = RestClient.builder().baseUrl(props.baseUrl()).requestFactory(factory).build();
    }

    /** One piece of the prompt: text or an inline image. */
    public sealed interface Part permits Text, Image {}

    public record Text(String text) implements Part {}

    public record Image(String mimeType, byte[] data) implements Part {}

    public boolean isConfigured() {
        return props.apiKey() != null && !props.apiKey().isBlank();
    }

    /**
     * Sends the parts and returns the parsed JSON response, constrained by {@code responseSchema}
     * (Gemini OpenAPI-subset schema).
     *
     * @throws AiUnavailableException when no model could answer
     */
    public JsonNode generateJson(String systemInstruction, List<Part> parts, Map<String, Object> responseSchema) {
        if (!isConfigured()) {
            throw new AiUnavailableException("Chưa cấu hình GEMINI_API_KEY");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("systemInstruction", Map.of("parts", List.of(Map.of("text", systemInstruction))));
        body.put("contents", List.of(Map.of("role", "user", "parts", parts.stream().map(GeminiClient::toWire).toList())));
        body.put("generationConfig", Map.of(
                "temperature", 0.1,
                "responseMimeType", "application/json",
                "responseSchema", responseSchema));

        RuntimeException last = null;
        for (String model : models()) {
            try {
                String raw = http.post()
                        .uri("/v1beta/models/{model}:generateContent", model)
                        .header("x-goog-api-key", props.apiKey())
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(String.class);
                return json.readTree(extractText(raw));
            } catch (RestClientResponseException e) {
                last = e;
                int code = e.getStatusCode().value();
                log.warn("Gemini model {} failed: HTTP {}", model, code);
                if (!(code == 429 || code >= 500)) {
                    break; // bad request / auth: another model will not help
                }
            } catch (ResourceAccessException | AiUnavailableException e) {
                last = e;
                log.warn("Gemini model {} failed: {}", model, e.getMessage());
            }
        }
        throw new AiUnavailableException("AI tạm thời không phản hồi", last);
    }

    private List<String> models() {
        List<String> models = new ArrayList<>();
        models.add(props.model());
        if (props.fallbackModels() != null) {
            props.fallbackModels().stream().map(String::trim).filter(m -> !m.isEmpty() && !models.contains(m))
                    .forEach(models::add);
        }
        return models;
    }

    private String extractText(String raw) {
        JsonNode root = json.readTree(raw);
        JsonNode parts = root.path("candidates").path(0).path("content").path("parts");
        StringBuilder text = new StringBuilder();
        for (JsonNode p : parts) {
            if (!p.path("thought").asBoolean(false) && p.has("text")) {
                text.append(p.path("text").asString());
            }
        }
        if (text.isEmpty()) {
            String reason = root.path("candidates").path(0).path("finishReason").asString("");
            throw new AiUnavailableException("Gemini trả về rỗng (" + reason + ")");
        }
        return text.toString();
    }

    private static Map<String, Object> toWire(Part part) {
        return switch (part) {
            case Text t -> Map.of("text", t.text());
            case Image i -> Map.of("inline_data", Map.of(
                    "mime_type", i.mimeType(),
                    "data", Base64.getEncoder().encodeToString(i.data())));
        };
    }

    public static class AiUnavailableException extends com.momoassistant.common.web.BusinessException {
        public AiUnavailableException(String message) {
            super("AI_UNAVAILABLE", message, HttpStatus.SERVICE_UNAVAILABLE);
        }

        public AiUnavailableException(String message, Throwable cause) {
            this(message);
            if (cause != null) {
                initCause(cause);
            }
        }
    }
}
