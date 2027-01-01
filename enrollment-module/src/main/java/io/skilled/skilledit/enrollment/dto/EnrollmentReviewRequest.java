package io.skilled.skilledit.enrollment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(name = "EnrollmentReviewRequest", description = "Optional note sent with a rejection.")
public record EnrollmentReviewRequest(
        @Schema(description = "Shown to the learner.", example = "Course is full")
        @Size(max = 500, message = "reason must be at most 500 characters") String reason
) {
}
