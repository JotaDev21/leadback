package dev.jotadev.leadback.contact;

import java.util.Locale;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

final class ContactSpecifications {

    private ContactSpecifications() {
    }

    static Specification<Contact> inCompany(UUID companyId) {
        return (root, query, cb) -> cb.equal(root.get("companyId"), companyId);
    }

    /** Parte do nome (sem diferenciar caixa) ou parte do telefone (só dígitos, a partir de 3). */
    static Specification<Contact> matching(String term) {
        return (root, query, cb) -> {
            if (term == null || term.isBlank()) {
                return null;
            }
            String like = "%" + escapeLike(term.trim().toLowerCase(Locale.ROOT)) + "%";
            var byName = cb.like(cb.lower(root.get("name")), like, '\\');
            String digits = term.replaceAll("\\D", "");
            return digits.length() < 3 ? byName : cb.or(byName, cb.like(root.get("phone"), "%" + digits + "%"));
        };
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
