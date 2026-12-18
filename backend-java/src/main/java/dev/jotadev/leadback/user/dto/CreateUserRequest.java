package dev.jotadev.leadback.user.dto;

import dev.jotadev.leadback.user.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @Schema(example = "Carla Atendimento") @NotBlank @Size(max = 120) String name,
        @Schema(example = "carla@exemplo.com") @NotBlank @Email @Size(max = 160) String email,
        @NotBlank @Size(min = 8, max = 72, message = "a senha deve ter entre 8 e 72 caracteres") String password,
        @Schema(description = "Padrão: member") Role role) {
}
