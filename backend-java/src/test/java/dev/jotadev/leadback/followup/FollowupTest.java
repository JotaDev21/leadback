package dev.jotadev.leadback.followup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.jotadev.leadback.shared.error.BusinessException;
import dev.jotadev.leadback.shared.error.ErrorCode;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FollowupTest {

    private static final Instant NOW = Instant.parse("2026-12-18T15:00:00Z");

    private final Followup followup = Followup.scheduled(UUID.randomUUID(), UUID.randomUUID(), "  Oi!  ",
            NOW.plusSeconds(3600), NOW);

    @Test
    void guardaMensagemSemEspacosNasPontas() {
        assertThat(followup.getMessage()).isEqualTo("Oi!");
        assertThat(followup.getStatus()).isEqualTo(FollowupStatus.SCHEDULED);
    }

    @Test
    void mensagemEmBrancoEhRecusada() {
        assertThatThrownBy(() -> Followup.scheduled(UUID.randomUUID(), UUID.randomUUID(), "   ", NOW, NOW))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void enviadoOuCanceladoNaoMudaMais() {
        followup.cancel();

        assertThatThrownBy(followup::cancel).isInstanceOf(BusinessException.class)
                .extracting("code").isEqualTo(ErrorCode.FOLLOWUP_NOT_SCHEDULED);
        assertThatThrownBy(() -> followup.reschedule("x", NOW)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> followup.markSent(NOW)).isInstanceOf(BusinessException.class);
    }

    @Test
    void atrasadoEhAgendadoComHorarioPassado() {
        assertThat(followup.isOverdue(NOW)).isFalse();
        assertThat(followup.isOverdue(NOW.plusSeconds(7200))).isTrue();
        followup.markSent(NOW.plusSeconds(7200));
        assertThat(followup.isOverdue(NOW.plusSeconds(9000))).isFalse();
        assertThat(followup.getSentAt()).isEqualTo(NOW.plusSeconds(7200));
    }
}
