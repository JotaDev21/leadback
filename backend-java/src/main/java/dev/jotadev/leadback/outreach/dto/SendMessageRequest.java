package dev.jotadev.leadback.outreach.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SendMessageRequest(
        @Schema(example = "Oi, Mariana! Conseguiu avaliar a proposta que te enviei?")
        @NotBlank @Size(max = 4000) String body) {
}
