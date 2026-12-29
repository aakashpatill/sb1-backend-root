package io.skilled.skilledit.openapi.schema;

import io.swagger.v3.oas.annotations.media.Schema;

import java.net.URI;
import java.time.Instant;

/** Documentation-only model of the RFC 9457 problem body that CatalogExceptionHandler returns. */
@Schema(name = "Problem", description = "Error body in RFC 9457 Problem Details format (application/problem+json).")
public record ProblemResponse(
        @Schema(description = "URI that identifies the problem type. `about:blank` when the HTTP status says it all.",
                example = "about:blank", defaultValue = "about:blank", format = "uri")
        URI type,

        @Schema(description = "Short, human-readable summary of the problem type.", example = "Resource Not Found")
        String title,

        @Schema(description = "HTTP status code of this response.", example = "404", minimum = "100", maximum = "599")
        int status,

        @Schema(description = "Human-readable explanation of this occurrence.",
                example = "Category not found with ID: 3fa85f64-5717-4562-b3fc-2c963f66afa6")
        String detail,

        @Schema(description = "Request path where the problem happened.",
                example = "/api/v1/category/3fa85f64-5717-4562-b3fc-2c963f66afa6", format = "uri-reference")
        URI instance,

        @Schema(description = "When the error happened (UTC).", example = "2026-12-29T10:15:30Z")
        Instant timestamp
) {
}
