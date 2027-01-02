package io.skilled.skilledit.identity.dto;

import io.skilled.skilledit.identity.domain.AccountStatus;
import io.skilled.skilledit.identity.domain.InstructorStatus;
import io.skilled.skilledit.identity.domain.UserAccount;
import io.skilled.skilledit.security.PlatformRole;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Schema(name = "AdminUser", description = "A user as admins see them.")
public record AdminUserResponse(
        @Schema(example = "5f0c2a4e-1b2c-4d3e-8f90-a1b2c3d4e5f6", requiredMode = Schema.RequiredMode.REQUIRED)
        UUID userId,

        @Schema(example = "ada@example.com", requiredMode = Schema.RequiredMode.REQUIRED)
        String email,

        @Schema(example = "Ada Lovelace", requiredMode = Schema.RequiredMode.REQUIRED)
        String fullName,

        @Schema(example = "https://lh3.googleusercontent.com/a/photo")
        String avatarUrl,

        @ArraySchema(arraySchema = @Schema(requiredMode = Schema.RequiredMode.REQUIRED),
                schema = @Schema(implementation = PlatformRole.class))
        List<PlatformRole> roles,

        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        InstructorStatus instructorStatus,

        @Schema(description = "`ACTIVE` or `SUSPENDED`.", example = "ACTIVE", requiredMode = Schema.RequiredMode.REQUIRED)
        AccountStatus status,

        @Schema(example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
        boolean emailVerified,

        @Schema(description = "When the account was created (UTC).", example = "2026-12-29T10:15:30Z",
                requiredMode = Schema.RequiredMode.REQUIRED)
        Instant createdAt
) {
    public static AdminUserResponse from(UserAccount user) {
        return new AdminUserResponse(user.getUserId(), user.getEmail(), user.getFullName(), user.getAvatarUrl(),
                user.sortedRoles(), user.getInstructorStatus(), user.getStatus(), user.isEmailVerified(),
                user.getCreatedAt());
    }
}
