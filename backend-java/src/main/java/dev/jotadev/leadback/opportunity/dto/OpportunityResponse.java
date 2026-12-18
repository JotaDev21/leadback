package dev.jotadev.leadback.opportunity.dto;

import dev.jotadev.leadback.contact.Contact;
import dev.jotadev.leadback.opportunity.Opportunity;
import dev.jotadev.leadback.opportunity.OpportunityCategory;
import dev.jotadev.leadback.opportunity.OpportunityStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Campos do tipo {@code Opportunity} do painel, com nome e telefone do contato para a lista não precisar de join no front. */
public record OpportunityResponse(UUID id, UUID companyId, UUID contactId, String contactName, String contactPhone,
                                  OpportunityCategory category, String categoryLabel, int score,
                                  BigDecimal estimatedValue, String reason, String summary, String intent,
                                  OpportunityStatus status, Instant lastInteraction, Instant recoveredAt) {

    public static OpportunityResponse from(Opportunity o, Contact contact) {
        return new OpportunityResponse(o.getId(), o.getCompanyId(), o.getContactId(),
                contact == null ? null : contact.getName(), contact == null ? null : contact.getPhone(),
                o.getCategory(), o.getCategory().label(), o.getScore(), o.getEstimatedValue(), o.getReason(),
                o.getSummary(), o.getIntent(), o.getStatus(), o.getLastInteraction(), o.getRecoveredAt());
    }
}
