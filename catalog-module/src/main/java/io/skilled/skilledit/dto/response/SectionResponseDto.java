package io.skilled.skilledit.dto.response;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Schema(name = "Section", description = "A section of a course's curriculum, with its lessons.")
public record SectionResponseDto(
        @Schema(description = "Section ID.", example = "9b2d7f1e-3c4a-4e5b-8f6a-1d2c3b4a5e6f",
                accessMode = Schema.AccessMode.READ_ONLY, requiredMode = Schema.RequiredMode.REQUIRED)
        UUID sectionId,

        @Schema(description = "ID of the course the section belongs to.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6",
                accessMode = Schema.AccessMode.READ_ONLY, requiredMode = Schema.RequiredMode.REQUIRED)
        UUID courseId,

        @Schema(description = "Section title.", example = "Getting Started", requiredMode = Schema.RequiredMode.REQUIRED)
        String title,

        @Schema(description = "Position within the course (1-based).", example = "1",
                accessMode = Schema.AccessMode.READ_ONLY, requiredMode = Schema.RequiredMode.REQUIRED)
        Integer displayOrder,

        @Schema(description = "When the section was created (UTC).", example = "2026-12-29T10:15:30Z", accessMode = Schema.AccessMode.READ_ONLY)
        Instant createdAt,

        @Schema(description = "When the section was last changed (UTC).", example = "2026-12-29T10:15:30Z", accessMode = Schema.AccessMode.READ_ONLY)
        Instant updatedAt,

        @ArraySchema(arraySchema = @Schema(description = "Lessons in display order. Empty for a new section.",
                accessMode = Schema.AccessMode.READ_ONLY))
        List<LessonSummaryDto> lessons
) {
}
