package dev.jotadev.leadback.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configuração do JWT, lida do ambiente. A aplicação não sobe sem {@code JWT_SECRET}
 * ou com segredo curto demais para HS256.
 */
@Validated
@ConfigurationProperties("leadback.security.jwt")
public record JwtProperties(
        @NotBlank @Size(min = 32, message = "JWT_SECRET precisa ter pelo menos 32 caracteres") String secret,
        @NotNull Duration expiration,
        @NotBlank String issuer) {
}
