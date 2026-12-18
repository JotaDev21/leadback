package dev.jotadev.leadback.shared.error;

import dev.jotadev.leadback.shared.web.RequestIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

@Component
public class ApiErrorFactory {

    private final Clock clock;

    public ApiErrorFactory(Clock clock) {
        this.clock = clock;
    }

    public ApiError create(ErrorCode code, String message, HttpServletRequest request) {
        return create(code, message, request, List.of());
    }

    public ApiError create(ErrorCode code, String message, HttpServletRequest request,
                           List<ApiError.FieldViolation> details) {
        return new ApiError(
                Instant.now(clock),
                code.status().value(),
                code.name(),
                message,
                request.getRequestURI(),
                MDC.get(RequestIdFilter.MDC_KEY),
                details);
    }
}
