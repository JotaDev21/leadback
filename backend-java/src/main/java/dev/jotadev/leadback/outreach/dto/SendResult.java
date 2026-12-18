package dev.jotadev.leadback.outreach.dto;

import dev.jotadev.leadback.followup.dto.FollowupResponse;
import dev.jotadev.leadback.messaging.dto.MessageResponse;
import java.util.List;

/** Mensagem enviada, follow-ups cancelados por ela e os novos agendados pelas regras automáticas. */
public record SendResult(MessageResponse message, int cancelledFollowups, List<FollowupResponse> scheduledFollowups) {
}
