package io.skilled.skilledit.dto.response;

import java.util.UUID;

/**
 * One reason a course cannot be published. {@code sectionId} and {@code lessonId} are set when the
 * problem belongs to a specific section or lesson, so the FE can point at it.
 */
public record PublishViolation(
        String code,
        UUID sectionId,
        UUID lessonId,
        String message
) {
    public static final String NO_SECTIONS = "NO_SECTIONS";
    public static final String EMPTY_SECTION = "EMPTY_SECTION";
    public static final String VIDEO_NOT_READY = "VIDEO_NOT_READY";
}
