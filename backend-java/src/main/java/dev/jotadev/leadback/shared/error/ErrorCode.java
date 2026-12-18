package dev.jotadev.leadback.shared.error;

import org.springframework.http.HttpStatus;

/**
 * Códigos estáveis de erro. O front decide o que fazer pelo {@code code}, não pela mensagem.
 */
public enum ErrorCode {
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST),
    MALFORMED_REQUEST(HttpStatus.BAD_REQUEST),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED),
    FORBIDDEN(HttpStatus.FORBIDDEN),
    NOT_FOUND(HttpStatus.NOT_FOUND),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED),
    EMAIL_ALREADY_REGISTERED(HttpStatus.CONFLICT),
    CONTACT_DUPLICATE_PHONE(HttpStatus.CONFLICT),
    CONCURRENT_MODIFICATION(HttpStatus.CONFLICT),
    DATA_CONFLICT(HttpStatus.CONFLICT),
    WHATSAPP_NOT_CONNECTED(HttpStatus.UNPROCESSABLE_ENTITY),
    INVALID_STATUS_TRANSITION(HttpStatus.UNPROCESSABLE_ENTITY),
    FOLLOWUP_NOT_SCHEDULED(HttpStatus.UNPROCESSABLE_ENTITY),
    NOTHING_TO_ANALYZE(HttpStatus.UNPROCESSABLE_ENTITY),
    BUSINESS_RULE_VIOLATION(HttpStatus.UNPROCESSABLE_ENTITY),
    WHATSAPP_PROVIDER_ERROR(HttpStatus.BAD_GATEWAY),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR);

    private final HttpStatus status;

    ErrorCode(HttpStatus status) {
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
