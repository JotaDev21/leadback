package dev.jotadev.leadback.company;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class BusinessHoursTest {

    private static final ZoneId SP = ZoneId.of("America/Sao_Paulo");
    private final BusinessHours hours = new BusinessHours(LocalTime.of(9, 0), LocalTime.of(18, 0), SP);

    @Test
    void dentroDoExpedienteMantemHorario() {
        Instant base = Instant.parse("2026-12-18T13:00:00Z"); // 10h em SP
        assertThat(hours.nextBusinessTime(base, Duration.ofHours(24))).isEqualTo("2026-12-19T13:00:00Z");
    }

    @Test
    void antesDaAberturaVaiParaAberturaDoMesmoDia() {
        Instant base = Instant.parse("2026-12-18T09:00:00Z"); // 6h em SP
        assertThat(hours.nextBusinessTime(base, Duration.ofHours(24))).isEqualTo("2026-12-19T12:00:00Z");
    }

    @Test
    void depoisDoFechamentoVaiParaAberturaDoDiaSeguinte() {
        Instant base = Instant.parse("2026-12-18T22:00:00Z"); // 19h em SP
        assertThat(hours.nextBusinessTime(base, Duration.ofHours(24))).isEqualTo("2026-12-20T12:00:00Z");
    }

    @Test
    void exatamenteNoFechamentoJaContaComoFora() {
        Instant base = Instant.parse("2026-12-18T21:00:00Z"); // 18h em SP
        assertThat(hours.nextBusinessTime(base, Duration.ofHours(72))).isEqualTo("2026-12-22T12:00:00Z");
    }

    @Test
    void usaFusoDaEmpresaENaoUtc() {
        BusinessHours lisboa = new BusinessHours(LocalTime.of(9, 0), LocalTime.of(18, 0), ZoneId.of("Europe/Lisbon"));
        Instant base = Instant.parse("2026-12-18T13:00:00Z"); // 13h em Lisboa, 10h em SP
        assertThat(lisboa.nextBusinessTime(base, Duration.ofHours(6))).isEqualTo("2026-12-19T09:00:00Z");
        assertThat(hours.nextBusinessTime(base, Duration.ofHours(6))).isEqualTo("2026-12-18T19:00:00Z");
    }
}
