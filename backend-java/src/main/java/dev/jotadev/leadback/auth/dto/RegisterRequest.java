package dev.jotadev.leadback.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Cria a conta e uma empresa nova com o usuário como owner, como o cadastro do LeadBack.")
public record RegisterRequest(
        @Schema(example = "Maria Souza") @NotBlank @Size(max = 120) String name,
        @Schema(example = "maria@exemplo.com") @NotBlank @Email @Size(max = 160) String email,
        @Schema(example = "senhaForte123")
        @NotBlank @Size(min = 8, max = 72, message = "a senha deve ter entre 8 e 72 caracteres") String password,
        @Schema(description = "Padrão: Minha empresa", example = "Estúdio Exemplo") @Size(max = 120) String companyName) {
}
