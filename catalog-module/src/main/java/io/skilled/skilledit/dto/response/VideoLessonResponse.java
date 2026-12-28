package io.skilled.skilledit.dto.response;

import io.skilled.skilledit.internal.VideoStatus;

import java.util.UUID;

public record VideoLessonResponse(
        UUID lessonId,
        UUID sectionId,
        String title,
        Integer displayOrder,
        VideoStatus videoStatus,
        String objectPath,
        Long sizeBytes,
        String contentType
) {
}
