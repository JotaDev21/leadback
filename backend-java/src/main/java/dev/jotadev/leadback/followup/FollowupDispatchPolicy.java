package dev.jotadev.leadback.followup;

import java.time.Instant;

/**
 * Porta de {@code maySendFollowup} (integrations/whatsapp.ts). O worker confere isto imediatamente antes
 * de enviar, porque entre agendar e enviar o cliente pode ter respondido.
 */
public final class FollowupDispatchPolicy {

    private FollowupDispatchPolicy() {
    }

    public static boolean maySend(FollowupStatus status, Instant scheduledAt, Instant createdAt,
                                  Instant latestInboundAt, Instant now) {
        return status == FollowupStatus.SCHEDULED
                && !scheduledAt.isAfter(now)
                && (latestInboundAt == null || latestInboundAt.isBefore(createdAt));
    }

    /** O cliente respondeu depois que o follow-up foi criado: ele não deve mais sair. */
    public static boolean customerRepliedSince(Instant createdAt, Instant latestInboundAt) {
        return latestInboundAt != null && !latestInboundAt.isBefore(createdAt);
    }
}
