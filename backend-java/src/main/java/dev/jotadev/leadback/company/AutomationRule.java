package dev.jotadev.leadback.company;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

/** Retorno automático depois de uma mensagem enviada: 24h, 72h ou 7 dias. */
@Entity
@Table(name = "automation_rules")
public class AutomationRule {

    /** Valores aceitos pelo CHECK do schema. */
    public static final List<Integer> ALLOWED_DELAYS = List.of(24, 72, 168);

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "company_id", nullable = false, updatable = false)
    private UUID companyId;

    @Column(name = "delay_hours", nullable = false, updatable = false)
    private int delayHours;

    @Column(nullable = false)
    private boolean enabled;

    protected AutomationRule() {
    }

    public AutomationRule(UUID companyId, int delayHours, boolean enabled) {
        if (!ALLOWED_DELAYS.contains(delayHours)) {
            throw new IllegalArgumentException("delay_hours deve ser 24, 72 ou 168");
        }
        this.companyId = companyId;
        this.delayHours = delayHours;
        this.enabled = enabled;
    }

    /** Mesmo padrão do trigger provision_user: 24h ligado, 72h e 7 dias desligados. */
    public static List<AutomationRule> defaultsFor(UUID companyId) {
        return List.of(new AutomationRule(companyId, 24, true),
                new AutomationRule(companyId, 72, false),
                new AutomationRule(companyId, 168, false));
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Duration delay() {
        return Duration.ofHours(delayHours);
    }

    public UUID getId() {
        return id;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public int getDelayHours() {
        return delayHours;
    }

    public boolean isEnabled() {
        return enabled;
    }
}
