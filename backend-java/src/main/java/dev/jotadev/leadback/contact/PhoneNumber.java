package dev.jotadev.leadback.contact;

import dev.jotadev.leadback.shared.error.BusinessException;
import dev.jotadev.leadback.shared.error.ErrorCode;

/**
 * Normaliza telefone brasileiro em E.164: "(11) 98765-0000", "11987650000" e "+55 11 98765 0000"
 * viram "+5511987650000". O schema original tem {@code unique(company_id, phone)} sobre o texto cru,
 * então a mesma pessoa digitada de dois jeitos passava. Aqui não passa.
 */
public final class PhoneNumber {

    private PhoneNumber() {
    }

    public static String normalize(String raw) {
        if (raw == null) {
            throw invalid();
        }
        String digits = raw.replaceAll("\\D", "");
        boolean explicitCountry = raw.strip().startsWith("+");
        if (!explicitCountry && (digits.length() == 10 || digits.length() == 11)) {
            digits = "55" + digits;
        }
        if (!digits.startsWith("55") || digits.length() < 12 || digits.length() > 13) {
            throw invalid();
        }
        return "+" + digits;
    }

    private static BusinessException invalid() {
        return new BusinessException(ErrorCode.VALIDATION_ERROR,
                "Telefone inválido. Use DDD + número, com ou sem +55.");
    }
}
