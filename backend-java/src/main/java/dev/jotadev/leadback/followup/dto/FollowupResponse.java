package dev.jotadev.leadback.followup.dto;

import dev.jotadev.leadback.followup.Followup;
import dev.jotadev.leadback.followup.FollowupStatus;
import java.time.Instant;
import java.util.UUID;

public record FollowupResponse(UUID id, UUID companyId, UUID contactId, String message, Instant scheduledAt,
                               FollowupStatus status, Instant sentAt, Instant createdAt, boolean overdue) {

    public static FollowupResponse from(Followup f, Instant now) {
        return new FollowupResponse(f.getId(), f.getCompanyId(), f.getContactId(), f.getMessage(), f.getScheduledAt(),
                f.getStatus(), f.getSentAt(), f.getCreatedAt(), f.isOverdue(now));
    }
}
