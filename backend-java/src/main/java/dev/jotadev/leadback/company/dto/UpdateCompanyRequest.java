package dev.jotadev.leadback.company.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalTime;

/** Só os campos que o painel deixa editar (o grant de update do schema original). */
public record UpdateCompanyRequest(
        @Schema(example = "Estúdio Exemplo") @NotBlank @Size(max = 120) String name,
        @Schema(example = "Arquitetura") @Size(max = 120) String segment,
        @Schema(example = "09:00", type = "string") @NotNull LocalTime businessStart,
        @Schema(example = "18:00", type = "string") @NotNull LocalTime businessEnd,
        @Schema(example = "America/Sao_Paulo", description = "Padrão: mantém o atual") @Size(max = 64) String timezone,
        @Schema(example = "1500.00") @NotNull @PositiveOrZero BigDecimal averageTicket,
        @Schema(example = "2") @Min(1) int agentCount) {
}
