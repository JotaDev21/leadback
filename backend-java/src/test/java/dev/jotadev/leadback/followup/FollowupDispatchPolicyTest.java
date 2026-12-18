package dev.jotadev.leadback.followup;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Mesmo caso de "dispatch blocks cancelled, future, and replied jobs" do LeadBack. */
class FollowupDispatchPolicyTest {

    private static final Instant SCHEDULED = Instant.parse("2030-01-02T00:00:00Z");
    private static final Instant CREATED = Instant.parse("2030-01-01T00:00:00Z");
    private static final Instant NOW = Instant.parse("2030-01-03T00:00:00Z");

    @Test
    void liberaAgendadoVencidoSemResposta() {
        assertThat(FollowupDispatchPolicy.maySend(FollowupStatus.SCHEDULED, SCHEDULED, CREATED, null, NOW)).isTrue();
    }

    @Test
    void bloqueiaQuandoClienteRespondeuDepoisDoAgendamento() {
        Instant reply = Instant.parse("2030-01-02T01:00:00Z");
        assertThat(FollowupDispatchPolicy.maySend(FollowupStatus.SCHEDULED, SCHEDULED, CREATED, reply, NOW)).isFalse();
        assertThat(FollowupDispatchPolicy.customerRepliedSince(CREATED, reply)).isTrue();
    }

    @Test
    void respostaAntigaNaoBloqueia() {
        Instant old = Instant.parse("2029-12-31T00:00:00Z");
        assertThat(FollowupDispatchPolicy.maySend(FollowupStatus.SCHEDULED, SCHEDULED, CREATED, old, NOW)).isTrue();
        assertThat(FollowupDispatchPolicy.customerRepliedSince(CREATED, old)).isFalse();
    }

    @Test
    void bloqueiaCanceladoEFuturo() {
        assertThat(FollowupDispatchPolicy.maySend(FollowupStatus.CANCELLED, SCHEDULED, CREATED, null, NOW)).isFalse();
        assertThat(FollowupDispatchPolicy.maySend(FollowupStatus.SCHEDULED, SCHEDULED, CREATED, null,
                Instant.parse("2029-01-01T00:00:00Z"))).isFalse();
    }
}
