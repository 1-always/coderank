package com.coderank.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "security")
public record SecurityProperties(
        @Valid Jwt jwt,
        @Valid RateLimit rateLimit
) {
    public record Jwt(
            @NotBlank String secret,
            @Min(1) long expirationMinutes
    ) {
    }

    public record RateLimit(
            @Min(1) int capacity,
            @Min(1) int refillTokens,
            @Min(1) long refillDurationSeconds
    ) {
    }
}
