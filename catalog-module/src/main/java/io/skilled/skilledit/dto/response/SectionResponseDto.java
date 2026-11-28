package io.skilled.skilledit.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SectionResponseDto(
        UUID sectionId,
        UUID courseId,
        String title,
        Integer displayOrder,
        Instant createdAt,
        Instant updatedAt,
        List<?> lessons // will populate when we build lesson DTOs
) {
}
