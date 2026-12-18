package dev.jotadev.leadback.shared.security;

import dev.jotadev.leadback.user.Role;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Quem está chamando, extraído do JWT. Faz o papel de {@code current_company_id()} do schema original:
 * toda consulta filtra por {@code companyId} daqui, nunca por um id vindo do cliente.
 */
public record AuthenticatedUser(UUID userId, UUID companyId, Role role, String email) {

    public static final String CLAIM_COMPANY = "company_id";
    public static final String CLAIM_ROLE = "role";
    public static final String CLAIM_EMAIL = "email";

    public static AuthenticatedUser from(Jwt jwt) {
        return new AuthenticatedUser(
                UUID.fromString(jwt.getSubject()),
                UUID.fromString(jwt.getClaimAsString(CLAIM_COMPANY)),
                Role.from(jwt.getClaimAsString(CLAIM_ROLE)),
                jwt.getClaimAsString(CLAIM_EMAIL));
    }

    public boolean isOwner() {
        return role == Role.OWNER;
    }
}
