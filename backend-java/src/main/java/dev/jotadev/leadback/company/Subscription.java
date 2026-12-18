package dev.jotadev.leadback.company;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;

/** Assinatura da empresa. Cobrança ainda não existe no LeadBack; nasce como plano demo inativo. */
@Entity
@Table(name = "subscriptions")
public class Subscription {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "company_id", nullable = false, updatable = false, unique = true)
    private UUID companyId;

    @Column(nullable = false, length = 40)
    private String plan = "demo";

    @Column(nullable = false, length = 40)
    private String status = "inactive";

    @Column(name = "provider_id", length = 120)
    private String providerId;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Subscription() {
    }

    public Subscription(UUID companyId) {
        this.companyId = companyId;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public String getPlan() {
        return plan;
    }

    public String getStatus() {
        return status;
    }
}
