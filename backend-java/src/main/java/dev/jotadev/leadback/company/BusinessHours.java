package dev.jotadev.leadback.company;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Porta de {@code nextBusinessTime} (lib/scheduling.ts): soma o atraso e, se cair antes do expediente,
 * empurra para a abertura do mesmo dia; se cair depois do fechamento, para a abertura do dia seguinte.
 * Diferença em relação ao painel: usa o fuso da empresa, não o do navegador.
 */
public record BusinessHours(LocalTime start, LocalTime end, ZoneId zone) {

    public Instant nextBusinessTime(Instant base, Duration delay) {
        ZonedDateTime date = base.plus(delay).atZone(zone);
        LocalTime time = date.toLocalTime();
        if (time.isBefore(start)) {
            return date.with(start).toInstant();
        }
        if (!time.isBefore(end)) {
            return date.plusDays(1).with(start).toInstant();
        }
        return date.toInstant();
    }
}
