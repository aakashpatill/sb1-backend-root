package io.skilled.skilledit.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

/**
 * One reason a course cannot be published. {@code sectionId} and {@code lessonId} are set when the
 * problem belongs to a specific section or lesson, so the FE can point at it.
 */
@Schema(name = "PublishViolation", description = "One reason the course cannot be published yet.")
public record PublishViolation(
        @Schema(description = """
                Machine-readable reason:
                * `NO_SECTIONS`: the course has no sections
                * `EMPTY_SECTION`: a section has no lessons (`sectionId` is set)
                * `VIDEO_NOT_READY`: a video lesson has not finished processing (`sectionId` and `lessonId` are set)""",
                allowableValues = {NO_SECTIONS, EMPTY_SECTION, VIDEO_NOT_READY},
                example = "EMPTY_SECTION", requiredMode = Schema.RequiredMode.REQUIRED)
        String code,

        @Schema(description = "The section the problem belongs to, if any.", example = "9b2d7f1e-3c4a-4e5b-8f6a-1d2c3b4a5e6f")
        UUID sectionId,

        @Schema(description = "The lesson the problem belongs to, if any.", example = "1e2d3c4b-5a69-4788-97a6-b5c4d3e2f1a0")
        UUID lessonId,

        @Schema(description = "Human-readable explanation.", example = "Section 'Getting Started' has no lessons",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String message
) {
    public static final String NO_SECTIONS = "NO_SECTIONS";
    public static final String EMPTY_SECTION = "EMPTY_SECTION";
    public static final String VIDEO_NOT_READY = "VIDEO_NOT_READY";
}
