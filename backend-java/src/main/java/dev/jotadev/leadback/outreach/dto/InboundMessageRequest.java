package dev.jotadev.leadback.outreach.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

@Schema(description = "Mensagem recebida do cliente. É o que um webhook do provedor de WhatsApp entregaria.")
public record InboundMessageRequest(
        @Schema(example = "Oi! Quero começar ainda este mês.") @NotBlank @Size(max = 4000) String body,
        @Schema(description = "Id da mensagem no provedor. Repetido = ignorado (webhook reenviado).",
                example = "wamid.HBgM...") @Size(max = 120) String providerId,
        @Schema(description = "Quando o cliente mandou. Padrão: agora.") Instant receivedAt) {
}
