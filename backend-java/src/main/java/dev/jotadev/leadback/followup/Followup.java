package dev.jotadev.leadback.followup;

import dev.jotadev.leadback.shared.error.BusinessException;
import dev.jotadev.leadback.shared.error.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Mensagem de retorno agendada para um contato. Só o que está {@code scheduled} pode mudar. */
@Entity
@Table(name = "followups")
public class Followup {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "company_id", nullable = false, updatable = false)
    private UUID companyId;

    @Column(name = "contact_id", nullable = false, updatable = false)
    private UUID contactId;

    @Column(nullable = false, columnDefinition = "text")
    private String message;

    @Column(name = "scheduled_at", nullable = false)
    private Instant scheduledAt;

    @Column(nullable = false, length = 10)
    private FollowupStatus status = FollowupStatus.SCHEDULED;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Version
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Followup() {
    }

    public static Followup scheduled(UUID companyId, UUID contactId, String message, Instant scheduledAt, Instant now) {
        Followup f = new Followup();
        f.companyId = Objects.requireNonNull(companyId);
        f.contactId = Objects.requireNonNull(contactId);
        f.message = requireText(message);
        f.scheduledAt = Objects.requireNonNull(scheduledAt);
        f.createdAt = Objects.requireNonNull(now);
        return f;
    }

    /** Registro da mensagem enviada na hora, como o painel faz ao enviar (status sent, sent_at = agora). */
    public static Followup alreadySent(UUID companyId, UUID contactId, String message, Instant at) {
        Followup f = scheduled(companyId, contactId, message, at, at);
        f.status = FollowupStatus.SENT;
        f.sentAt = at;
        return f;
    }

    public void reschedule(String message, Instant scheduledAt) {
        requireScheduled("editado");
        this.message = requireText(message);
        this.scheduledAt = Objects.requireNonNull(scheduledAt);
    }

    public void cancel() {
        requireScheduled("cancelado");
        this.status = FollowupStatus.CANCELLED;
    }

    public void markSent(Instant at) {
        requireScheduled("enviado");
        this.status = FollowupStatus.SENT;
        this.sentAt = at;
    }

    public boolean isOverdue(Instant now) {
        return status == FollowupStatus.SCHEDULED && scheduledAt.isBefore(now);
    }

    private void requireScheduled(String action) {
        if (status != FollowupStatus.SCHEDULED) {
            throw new BusinessException(ErrorCode.FOLLOWUP_NOT_SCHEDULED,
                    "Só follow-up agendado pode ser " + action + ". Este está como " + status.code() + ".");
        }
    }

    private static String requireText(String message) {
        if (message == null || message.isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Escreva uma mensagem.");
        }
        return message.trim();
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

    public String getMessage() {
        return message;
    }

    public Instant getScheduledAt() {
        return scheduledAt;
    }

    public FollowupStatus getStatus() {
        return status;
    }

    public Instant getSentAt() {
        return sentAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
