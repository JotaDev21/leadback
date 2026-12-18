package dev.jotadev.leadback.shared.error;

/** Violação de regra de negócio. Vira resposta HTTP pelo status do {@link ErrorCode}. */
public class BusinessException extends RuntimeException {

    private final ErrorCode code;

    public BusinessException(ErrorCode code, String message) {
        super(message);
        this.code = code;
    }

    public ErrorCode code() {
        return code;
    }
}
