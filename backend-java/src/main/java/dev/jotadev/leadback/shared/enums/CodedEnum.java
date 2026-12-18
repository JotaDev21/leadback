package dev.jotadev.leadback.shared.enums;

import java.util.Locale;

/**
 * Enum que trafega em minúsculo no JSON e no banco ({@code hot_lead}, {@code open}, {@code owner}),
 * igual ao LeadBack em TypeScript, mas continua com constantes em maiúsculo no Java.
 */
public interface CodedEnum {

    String name();

    default String code() {
        return name().toLowerCase(Locale.ROOT);
    }

    static <E extends Enum<E> & CodedEnum> E parse(Class<E> type, String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        String wanted = code.trim();
        for (E constant : type.getEnumConstants()) {
            if (constant.name().equalsIgnoreCase(wanted)) {
                return constant;
            }
        }
        throw new IllegalArgumentException("Valor inválido '" + code + "'. Aceitos: "
                + java.util.Arrays.stream(type.getEnumConstants()).map(CodedEnum::code).toList());
    }
}
