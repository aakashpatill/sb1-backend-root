package io.skilled.skilledit.openapi.schema;

import io.skilled.skilledit.dto.response.FieldErrorDto;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.net.URI;
import java.time.Instant;
import java.util.List;

/** Documentation-only: the 400 body for a request that fails bean validation. */
@Schema(name = "ValidationProblem", description = "Problem Details for a request body that failed validation, with one entry per invalid field.")
public record ValidationProblemResponse(
        @Schema(example = "about:blank", format = "uri") URI type,
        @Schema(example = "Invalid Request Content") String title,
        @Schema(example = "400") int status,
        @Schema(example = "Validation failed for one or more fields") String detail,
        @Schema(example = "/api/v1/category", format = "uri-reference") URI instance,
        @Schema(example = "2026-12-29T10:15:30Z") Instant timestamp,

        @ArraySchema(arraySchema = @Schema(description = "The fields that failed validation."))
        List<FieldErrorDto> errors
) {
}
