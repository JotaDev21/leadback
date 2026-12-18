package dev.jotadev.leadback.opportunity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.jotadev.leadback.shared.error.BusinessException;
import dev.jotadev.leadback.shared.error.ErrorCode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OpportunityTest {

    private static final Instant NOW = Instant.parse("2026-12-18T15:00:00Z");

    private final Opportunity opportunity = Opportunity.open(UUID.randomUUID(), UUID.randomUUID(),
            new Classification(OpportunityCategory.HOT_LEAD, 91, new BigDecimal("1500"), "motivo", "texto"),
            NOW.minusSeconds(3600), NOW);

    @Test
    void recuperarGravaDataDaRecuperacao() {
        opportunity.changeStatus(OpportunityStatus.RECOVERED, NOW);

        assertThat(opportunity.getStatus()).isEqualTo(OpportunityStatus.RECOVERED);
        assertThat(opportunity.getRecoveredAt()).isEqualTo(NOW);
    }

    @Test
    void recuperadaEhFinal() {
        opportunity.changeStatus(OpportunityStatus.RECOVERED, NOW);

        assertThatThrownBy(() -> opportunity.changeStatus(OpportunityStatus.OPEN, NOW))
                .isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo(ErrorCode.INVALID_STATUS_TRANSITION);
    }

    @Test
    void ignoradaPodeSerReaberta() {
        opportunity.changeStatus(OpportunityStatus.IGNORED, NOW);
        opportunity.changeStatus(OpportunityStatus.OPEN, NOW);

        assertThat(opportunity.getStatus()).isEqualTo(OpportunityStatus.OPEN);
        assertThat(opportunity.getRecoveredAt()).isNull();
    }

    @Test
    void mesmoStatusEhRecusado() {
        assertThatThrownBy(() -> opportunity.changeStatus(OpportunityStatus.OPEN, NOW))
                .isInstanceOf(BusinessException.class);
    }
}
