package dev.jotadev.leadback.followup.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record UpdateFollowupRequest(@NotBlank @Size(max = 4000) String message, @NotNull Instant scheduledAt) {
}
