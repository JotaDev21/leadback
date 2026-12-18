package dev.jotadev.leadback.shared.error;

import java.time.Instant;
import java.util.List;

/**
 * Formato único de erro da API. Todo erro sai assim, inclusive 401/403 gerados pelo Spring Security.
 */
public record ApiError(
        Instant timestamp,
        int status,
        String code,
        String message,
        String path,
        String requestId,
        List<FieldViolation> details) {

    public record FieldViolation(String field, String message) {
    }
}
