package dev.jotadev.leadback.messaging.dto;

import dev.jotadev.leadback.messaging.Direction;
import dev.jotadev.leadback.messaging.Message;
import java.time.Instant;
import java.util.UUID;

/** Mesmos campos do tipo {@code Message} do painel. */
public record MessageResponse(UUID id, UUID companyId, UUID contactId, UUID conversationId, Direction direction,
                              String body, String providerId, Instant createdAt) {

    public static MessageResponse from(Message m) {
        return new MessageResponse(m.getId(), m.getCompanyId(), m.getContactId(), m.getConversationId(),
                m.getDirection(), m.getBody(), m.getProviderId(), m.getCreatedAt());
    }
}
