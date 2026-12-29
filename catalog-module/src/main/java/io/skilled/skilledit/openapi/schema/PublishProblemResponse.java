package io.skilled.skilledit.openapi.schema;

import io.skilled.skilledit.dto.response.PublishViolation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.net.URI;
import java.time.Instant;
import java.util.List;

/** Documentation-only: the 409 body when a course does not meet the publish rules. */
@Schema(name = "PublishProblem", description = "Problem Details for a course that cannot be published yet, listing every reason.")
public record PublishProblemResponse(
        @Schema(example = "about:blank", format = "uri") URI type,
        @Schema(example = "Course Not Ready To Publish") String title,
        @Schema(example = "409") int status,
        @Schema(example = "Course is not ready to publish") String detail,
        @Schema(example = "/api/v1/courses/3fa85f64-5717-4562-b3fc-2c963f66afa6/publish", format = "uri-reference") URI instance,
        @Schema(example = "2026-12-29T10:15:30Z") Instant timestamp,

        @ArraySchema(arraySchema = @Schema(description = "Every rule the course currently breaks."))
        List<PublishViolation> violations
) {
}
