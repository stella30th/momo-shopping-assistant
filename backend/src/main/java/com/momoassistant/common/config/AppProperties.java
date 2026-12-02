package com.momoassistant.common.config;

import java.time.Duration;
import java.time.ZoneId;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        ZoneId zone,
        Cors cors,
        Jwt jwt,
        Uploads uploads,
        Ai ai,
        Demo demo) {

    public record Cors(List<String> allowedOrigins) {}

    public record Jwt(String secret, Duration ttl) {}

    public record Uploads(String dir) {}

    public record Ai(String apiKey, String model, List<String> fallbackModels, String baseUrl, Duration timeout) {}

    /** @param resetOnLogin every demo login reloads the sample data (set false to share one demo account) */
    public record Demo(String email, boolean resetOnLogin) {}
}
