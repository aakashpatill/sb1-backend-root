package io.skilled.skilledit.dto.response;

import io.skilled.skilledit.internal.LessonType;
import io.skilled.skilledit.internal.VideoStatus;

import java.util.UUID;

public record LessonSummaryDto(
        UUID lessonId,
        String title,
        LessonType lessonType,
        Integer displayOrder,
        VideoStatus videoStatus,
        Integer durationSeconds,
        String transcodeErrorMessage
) {
}
