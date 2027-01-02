package io.skilled.skilledit.identity.dto;

import io.skilled.skilledit.identity.domain.InstructorStatus;
import io.skilled.skilledit.identity.domain.UserAccount;
import io.skilled.skilledit.security.PlatformRole;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.UUID;

@Schema(name = "User", description = "The signed-in user.")
public record UserResponse(
        @Schema(description = "User ID; the access token's `sub`.", example = "5f0c2a4e-1b2c-4d3e-8f90-a1b2c3d4e5f6",
                requiredMode = Schema.RequiredMode.REQUIRED)
        UUID userId,

        @Schema(description = "Normalized email.", example = "ada@example.com", requiredMode = Schema.RequiredMode.REQUIRED)
        String email,

        @Schema(description = "Display name.", example = "Ada Lovelace", requiredMode = Schema.RequiredMode.REQUIRED)
        String fullName,

        @Schema(description = "Profile picture URL (from Google), if any.", example = "https://lh3.googleusercontent.com/a/photo")
        String avatarUrl,

        @ArraySchema(arraySchema = @Schema(description = "Platform roles. Every user is a `LEARNER`; admins hold all three.",
                requiredMode = Schema.RequiredMode.REQUIRED), schema = @Schema(implementation = PlatformRole.class))
        List<PlatformRole> roles,

        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        InstructorStatus instructorStatus,

        @Schema(description = "Whether the email is verified (always true for Google sign-in).", example = "false",
                requiredMode = Schema.RequiredMode.REQUIRED)
        boolean emailVerified
) {
    public static UserResponse from(UserAccount user) {
        return new UserResponse(user.getUserId(), user.getEmail(), user.getFullName(), user.getAvatarUrl(),
                user.sortedRoles(), user.getInstructorStatus(), user.isEmailVerified());
    }
}
