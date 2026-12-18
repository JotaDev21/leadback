package dev.jotadev.leadback.messaging;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Mensagem da conversa. Imutável: o que foi dito no WhatsApp não se edita. */
@Entity
@Table(name = "messages")
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "company_id", nullable = false, updatable = false)
    private UUID companyId;

    @Column(name = "contact_id", nullable = false, updatable = false)
    private UUID contactId;

    @Column(name = "conversation_id", nullable = false, updatable = false)
    private UUID conversationId;

    @Column(name = "provider_id", length = 120, updatable = false, unique = true)
    private String providerId;

    @Column(nullable = false, length = 10, updatable = false)
    private Direction direction;

    @Column(nullable = false, columnDefinition = "text", updatable = false)
    private String body;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Message() {
    }

    public Message(Conversation conversation, UUID companyId, Direction direction, String body, String providerId,
                   Instant createdAt) {
        this.companyId = Objects.requireNonNull(companyId);
        this.contactId = conversation.getContactId();
        this.conversationId = conversation.getId();
        this.direction = Objects.requireNonNull(direction);
        this.body = Objects.requireNonNull(body);
        this.providerId = providerId;
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    public UUID getId() {
        return id;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public UUID getContactId() {
        return contactId;
    }

    public UUID getConversationId() {
        return conversationId;
    }

    public String getProviderId() {
        return providerId;
    }

    public Direction getDirection() {
        return direction;
    }

    public String getBody() {
        return body;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
