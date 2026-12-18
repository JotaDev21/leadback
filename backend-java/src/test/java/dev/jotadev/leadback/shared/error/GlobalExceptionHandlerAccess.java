package dev.jotadev.leadback.shared.error;

/** Expõe o helper package-private para o teste em outro pacote. */
public final class GlobalExceptionHandlerAccess {

    private GlobalExceptionHandlerAccess() {
    }

    public static String snakeCase(String field) {
        return GlobalExceptionHandler.snakeCase(field);
    }
}
