package dev.jotadev.leadback.auth.dto;

import dev.jotadev.leadback.user.dto.UserResponse;
import java.time.Instant;

public record TokenResponse(String accessToken, String tokenType, Instant expiresAt, UserResponse user) {
}
