package dev.jotadev.leadback.user.dto;

import dev.jotadev.leadback.user.Role;
import dev.jotadev.leadback.user.User;
import java.time.Instant;
import java.util.UUID;

public record UserResponse(UUID id, UUID companyId, String name, String email, Role role, boolean active,
                           Instant createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getCompanyId(), user.getName(), user.getEmail(), user.getRole(),
                user.isActive(), user.getCreatedAt());
    }
}
