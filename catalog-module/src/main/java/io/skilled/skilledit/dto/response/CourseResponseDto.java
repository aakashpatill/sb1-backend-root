package io.skilled.skilledit.dto.response;

import io.skilled.skilledit.internal.CourseStatus;

import java.time.Instant;
import java.util.UUID;

public record CourseResponseDto(
        UUID courseId,
        UUID teacherId,
        UUID categoryId,
        String categoryName,
        String title,
        String shortDescription,
        String description,
        String slug,
        String thumbnailUrl,
        CourseStatus status,
        Integer totalSections,
        Instant createdAt,
        Instant updatedAt,
        Instant publishedAt
) {
}
