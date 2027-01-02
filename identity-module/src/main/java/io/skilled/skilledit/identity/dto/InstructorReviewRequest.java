package io.skilled.skilledit.identity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(name = "InstructorReviewRequest", description = "Optional reason when rejecting an instructor request.")
public record InstructorReviewRequest(
        @Schema(description = "Why the request was turned down; shown to the user.", example = "Please add a short bio first.",
                maxLength = 500)
        @Size(max = 500, message = "reason must be at most 500 characters") String reason
) {
}
