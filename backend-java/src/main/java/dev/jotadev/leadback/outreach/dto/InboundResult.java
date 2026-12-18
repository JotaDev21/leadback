package dev.jotadev.leadback.outreach.dto;

import dev.jotadev.leadback.messaging.dto.MessageResponse;

/** {@code duplicate = true} quando o provider_id já tinha sido recebido: nada foi gravado de novo. */
public record InboundResult(MessageResponse message, boolean duplicate, int cancelledFollowups) {
}
