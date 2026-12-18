package dev.jotadev.leadback.followup.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

@Schema(description = "Informe scheduled_at OU delay_hours. Com delay_hours, o horário cai no expediente da empresa.")
public record CreateFollowupRequest(
        @Schema(example = "Oi, Mariana! Conseguiu avaliar a proposta que te enviei?")
        @NotBlank @Size(max = 4000) String message,
        @Schema(example = "2026-12-21T13:00:00Z") Instant scheduledAt,
        @Schema(example = "24") @Min(1) @Max(720) Integer delayHours) {
}
