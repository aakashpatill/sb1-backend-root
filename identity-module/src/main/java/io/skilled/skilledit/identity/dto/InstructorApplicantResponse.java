package io.skilled.skilledit.identity.dto;

import io.skilled.skilledit.identity.domain.InstructorStatus;
import io.skilled.skilledit.identity.domain.UserAccount;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(name = "InstructorApplicant", description = "A user and where they are in becoming an instructor.")
public record InstructorApplicantResponse(
        @Schema(example = "5f0c2a4e-1b2c-4d3e-8f90-a1b2c3d4e5f6", requiredMode = Schema.RequiredMode.REQUIRED)
        UUID userId,

        @Schema(example = "ada@example.com", requiredMode = Schema.RequiredMode.REQUIRED)
        String email,

        @Schema(example = "Ada Lovelace", requiredMode = Schema.RequiredMode.REQUIRED)
        String fullName,

        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        InstructorStatus instructorStatus,

        @Schema(description = "When the account was created (UTC).", example = "2026-12-29T10:15:30Z")
        Instant registeredAt,

        @Schema(description = "Admin who last reviewed the request.", example = "0b1c2d3e-4f50-6172-8394-a5b6c7d8e9f0")
        UUID reviewedBy,

        @Schema(description = "When the request was last reviewed (UTC).", example = "2026-12-30T09:00:00Z")
        Instant reviewedAt,

        @Schema(description = "Reason given when rejected.", example = "Please add a short bio first.")
        String rejectNote
) {
    public static InstructorApplicantResponse from(UserAccount user) {
        return new InstructorApplicantResponse(user.getUserId(), user.getEmail(), user.getFullName(),
                user.getInstructorStatus(), user.getCreatedAt(), user.getInstructorReviewedBy(),
                user.getInstructorReviewedAt(), user.getInstructorRejectNote());
    }
}
