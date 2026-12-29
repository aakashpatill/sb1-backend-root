package io.skilled.skilledit.openapi.schema;

import io.swagger.v3.oas.annotations.media.Schema;

import java.net.URI;
import java.time.Instant;

/** Documentation-only: the 413 body when a video is over the size limit. */
@Schema(name = "VideoTooLargeProblem", description = "Problem Details for a video larger than the allowed maximum.")
public record VideoTooLargeProblemResponse(
        @Schema(example = "about:blank", format = "uri") URI type,
        @Schema(example = "Video Too Large") String title,
        @Schema(example = "413") int status,
        @Schema(example = "Video size 2147483648 bytes exceeds the maximum of 1073741824 bytes") String detail,
        @Schema(example = "/api/v1/sections/9b2d7f1e-3c4a-4e5b-8f6a-1d2c3b4a5e6f/lessons/video/upload-url", format = "uri-reference") URI instance,
        @Schema(example = "2026-12-29T10:15:30Z") Instant timestamp,

        @Schema(description = "Largest allowed video size, in bytes.", example = "1073741824")
        long maxSizeBytes
) {
}
