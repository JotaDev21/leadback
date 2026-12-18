package dev.jotadev.leadback.opportunity;

import dev.jotadev.leadback.shared.error.BusinessException;
import dev.jotadev.leadback.shared.error.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Oportunidade de recuperar uma conversa. Regras de status:
 * <ul>
 *   <li>open → recovered grava {@code recovered_at} (é o que entra no valor recuperado);</li>
 *   <li>open → ignored, e ignored → open para reabrir;</li>
 *   <li>recovered é final: mudar depois distorceria o relatório de valor recuperado.</li>
 * </ul>
 */
@Entity
@Table(name = "opportunities")
public class Opportunity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "company_id", nullable = false, updatable = false)
    private UUID companyId;

    @Column(name = "contact_id", nullable = false, updatable = false)
    private UUID contactId;

    @Column(nullable = false, length = 20)
    private OpportunityCategory category;

    @Column(nullable = false)
    private int score;

    @Column(name = "estimated_value", nullable = false, precision = 12, scale = 2)
    private BigDecimal estimatedValue = BigDecimal.ZERO;

    @Column(nullable = false, columnDefinition = "text")
    private String reason = "";

    @Column(nullable = false, columnDefinition = "text")
    private String summary = "";

    @Column(nullable = false, columnDefinition = "text")
    private String intent = "";

    @Column(nullable = false, length = 10)
    private OpportunityStatus status = OpportunityStatus.OPEN;

    @Column(name = "last_interaction", nullable = false)
    private Instant lastInteraction;

    @Column(name = "recovered_at")
    private Instant recoveredAt;

    @Version
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Opportunity() {
    }

    public static Opportunity open(UUID companyId, UUID contactId, Classification c, Instant lastInteraction,
                                   Instant now) {
        Opportunity o = new Opportunity();
        o.companyId = Objects.requireNonNull(companyId);
        o.contactId = Objects.requireNonNull(contactId);
        o.createdAt = now;
        o.reclassify(c, lastInteraction);
        return o;
    }

    /** Nova análise da mesma conversa atualiza a oportunidade aberta em vez de criar outra. */
    public void reclassify(Classification c, Instant lastInteraction) {
        if (status != OpportunityStatus.OPEN) {
            throw new IllegalStateException("Só oportunidade aberta é reclassificada");
        }
        this.category = c.category();
        this.score = c.score();
        this.estimatedValue = c.estimatedValue();
        this.reason = c.reason();
        this.lastInteraction = lastInteraction;
    }

    public void changeStatus(OpportunityStatus target, Instant now) {
        if (target == status) {
            throw new BusinessException(ErrorCode.INVALID_STATUS_TRANSITION,
                    "A oportunidade já está como " + target.code() + ".");
        }
        if (status == OpportunityStatus.RECOVERED) {
            throw new BusinessException(ErrorCode.INVALID_STATUS_TRANSITION,
                    "Oportunidade recuperada é final: ela já conta no valor recuperado.");
        }
        this.status = target;
        this.recoveredAt = target == OpportunityStatus.RECOVERED ? now : null;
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

    public OpportunityCategory getCategory() {
        return category;
    }

    public int getScore() {
        return score;
    }

    public BigDecimal getEstimatedValue() {
        return estimatedValue;
    }

    public String getReason() {
        return reason;
    }

    public String getSummary() {
        return summary;
    }

    public String getIntent() {
        return intent;
    }

    public OpportunityStatus getStatus() {
        return status;
    }

    public Instant getLastInteraction() {
        return lastInteraction;
    }

    public Instant getRecoveredAt() {
        return recoveredAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
