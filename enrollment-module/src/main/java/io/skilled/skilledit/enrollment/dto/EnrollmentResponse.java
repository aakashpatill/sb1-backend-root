package io.skilled.skilledit.enrollment.dto;

import io.skilled.skilledit.enrollment.domain.Enrollment;
import io.skilled.skilledit.enrollment.domain.EnrollmentStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(name = "Enrollment", description = "A learner's access to one course.")
public record EnrollmentResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "7c9e6679-7425-40de-944b-e07fc1f90ae7")
        UUID enrollmentId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "9b2f4d1a-6c3e-4f7a-8d5b-2e1c0a9f8b7d")
        UUID learnerId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        UUID courseId,
        @Schema(description = "The course's title.", example = "Intro to Spring Boot")
        String courseTitle,

        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        EnrollmentStatus status,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "2027-01-01T10:00:00Z")
        Instant requestedAt,
        @Schema(description = "Admin or instructor who reviewed the request.", example = "1b4e28ba-2fa1-11d2-883f-0016d3cca427")
        UUID reviewedBy,
        @Schema(example = "2027-01-02T09:30:00Z")
        Instant reviewedAt,
        @Schema(description = "Why the request was rejected or access revoked, when a reason was given.",
                example = "Course is full")
        String rejectionReason
) {
    public static EnrollmentResponse from(Enrollment e, String courseTitle) {
        return new EnrollmentResponse(e.getEnrollmentId(), e.getLearnerId(), e.getCourseId(), courseTitle, e.getStatus(),
                e.getRequestedAt(), e.getReviewedBy(), e.getReviewedAt(), e.getRejectionReason());
    }
}
