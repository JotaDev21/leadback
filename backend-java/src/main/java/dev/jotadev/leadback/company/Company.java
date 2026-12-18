package dev.jotadev.leadback.company;

import dev.jotadev.leadback.shared.error.BusinessException;
import dev.jotadev.leadback.shared.error.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;

/** Empresa cliente. É a fronteira de isolamento: nada cruza empresas. */
@Entity
@Table(name = "companies")
public class Company {

    public static final String DEFAULT_NAME = "Minha empresa";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 120)
    private String name = DEFAULT_NAME;

    @Column(nullable = false, length = 120)
    private String segment = "";

    @Column(name = "business_start", nullable = false)
    private LocalTime businessStart = LocalTime.of(9, 0);

    @Column(name = "business_end", nullable = false)
    private LocalTime businessEnd = LocalTime.of(18, 0);

    @Column(nullable = false, length = 64)
    private String timezone = "America/Sao_Paulo";

    @Column(name = "average_ticket", nullable = false, precision = 12, scale = 2)
    private BigDecimal averageTicket = BigDecimal.ZERO;

    @Column(name = "agent_count", nullable = false)
    private int agentCount = 1;

    @Column(name = "whatsapp_connected", nullable = false)
    private boolean whatsappConnected;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Company() {
    }

    public static Company named(String name) {
        Company company = new Company();
        if (name != null && !name.isBlank()) {
            company.name = name.trim();
        }
        return company;
    }

    /** Mesmas validações do painel (saveCompany) e dos CHECKs do schema. */
    public void updateProfile(String name, String segment, LocalTime businessStart, LocalTime businessEnd,
                              String timezone, BigDecimal averageTicket, int agentCount) {
        if (!businessStart.isBefore(businessEnd)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "O fim do expediente deve ser depois do início.");
        }
        if (averageTicket.signum() < 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Ticket médio não pode ser negativo.");
        }
        if (agentCount < 1) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "A empresa precisa de pelo menos um atendente.");
        }
        try {
            ZoneId.of(timezone);
        } catch (DateTimeException ex) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Fuso horário inválido: " + timezone);
        }
        this.name = name.trim();
        this.segment = segment == null ? "" : segment.trim();
        this.businessStart = businessStart;
        this.businessEnd = businessEnd;
        this.timezone = timezone;
        this.averageTicket = averageTicket;
        this.agentCount = agentCount;
    }

    public void setWhatsappConnected(boolean connected) {
        this.whatsappConnected = connected;
    }

    public BusinessHours businessHours() {
        return new BusinessHours(businessStart, businessEnd, ZoneId.of(timezone));
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getSegment() {
        return segment;
    }

    public LocalTime getBusinessStart() {
        return businessStart;
    }

    public LocalTime getBusinessEnd() {
        return businessEnd;
    }

    public String getTimezone() {
        return timezone;
    }

    public BigDecimal getAverageTicket() {
        return averageTicket;
    }

    public int getAgentCount() {
        return agentCount;
    }

    public boolean isWhatsappConnected() {
        return whatsappConnected;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Company other && id != null && id.equals(other.id));
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
