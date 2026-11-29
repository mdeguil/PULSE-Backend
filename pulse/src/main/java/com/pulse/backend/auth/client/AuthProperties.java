package com.pulse.backend.auth.client;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Auth service settings ({@code pulse.auth.*}). The base URL always comes from configuration (ACC-AUTH-11).
 */
@Validated
@ConfigurationProperties(prefix = "pulse.auth")
public record AuthProperties(
        @NotBlank String baseUrl,
        @NotBlank String mePath,
        @NotNull Duration connectTimeout,
        @NotNull Duration readTimeout) {
}
