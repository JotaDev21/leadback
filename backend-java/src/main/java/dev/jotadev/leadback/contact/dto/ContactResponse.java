package dev.jotadev.leadback.contact.dto;

import dev.jotadev.leadback.contact.Contact;
import java.time.Instant;
import java.util.UUID;

public record ContactResponse(UUID id, UUID companyId, String name, String phone, Instant createdAt) {

    public static ContactResponse from(Contact c) {
        return new ContactResponse(c.getId(), c.getCompanyId(), c.getName(), c.getPhone(), c.getCreatedAt());
    }
}
