package dev.jotadev.leadback.shared.error;

import java.util.UUID;

/**
 * Recurso inexistente ou fora do alcance do usuário. As duas situações respondem igual (404)
 * de propósito: não dá para descobrir se um id existe em outra organização.
 */
public class NotFoundException extends BusinessException {

    public NotFoundException(String resource, UUID id) {
        super(ErrorCode.NOT_FOUND, resource + " " + id + " não existe ou não está acessível para você.");
    }
}
