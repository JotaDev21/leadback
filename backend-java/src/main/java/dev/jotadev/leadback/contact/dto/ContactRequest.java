package dev.jotadev.leadback.contact.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ContactRequest(
        @Schema(example = "Mariana Costa") @NotBlank @Size(max = 120) String name,
        @Schema(example = "+55 11 98765-0000") @NotBlank @Size(max = 25) String phone) {
}
