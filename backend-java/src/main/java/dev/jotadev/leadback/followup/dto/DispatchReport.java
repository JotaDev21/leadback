package dev.jotadev.leadback.followup.dto;

/** Resultado de uma rodada do worker. */
public record DispatchReport(int sent, int cancelledByReply, int skipped) {
}
