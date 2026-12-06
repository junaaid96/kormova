package dev.kormova.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

@ConfigurationProperties(prefix = "kormova")
public record AppProperties(String siteUrl, Jwt jwt, Cors cors, Storage storage, Seed seed, RateLimit rateLimit, Ai ai) {
    public record Jwt(String secret, Duration ttl) {
    }

    public record Cors(List<String> allowedOrigins) {
    }

    public record Storage(String dir) {
    }

    public record Seed(boolean enabled) {
    }

    public record RateLimit(int authPerMinute, int aiPerMinute) {
    }

    public record Ai(int embeddingDimensions, Duration probeTimeout) {
    }
}
