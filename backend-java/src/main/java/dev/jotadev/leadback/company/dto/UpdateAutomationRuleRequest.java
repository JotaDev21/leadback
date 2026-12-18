package dev.jotadev.leadback.company.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateAutomationRuleRequest(@NotNull Boolean enabled) {
}
