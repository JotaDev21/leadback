package dev.jotadev.leadback.opportunity.dto;

import dev.jotadev.leadback.opportunity.OpportunityStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record ChangeOpportunityStatusRequest(
        @Schema(example = "recovered", allowableValues = {"open", "recovered", "ignored"}) @NotNull OpportunityStatus status) {
}
