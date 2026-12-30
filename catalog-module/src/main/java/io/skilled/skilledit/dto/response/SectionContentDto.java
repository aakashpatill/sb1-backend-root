package io.skilled.skilledit.dto.response;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.UUID;

@Schema(name = "SectionContent", description = "A section of the curriculum as a learner sees it.")
public record SectionContentDto(
        @Schema(description = "Section ID.", example = "9b2d7f1e-3c4a-4e5b-8f6a-1d2c3b4a5e6f", requiredMode = Schema.RequiredMode.REQUIRED)
        UUID sectionId,

        @Schema(description = "Section title.", example = "Getting Started", requiredMode = Schema.RequiredMode.REQUIRED)
        String title,

        @Schema(description = "Position within the course (1-based).", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        Integer displayOrder,

        @ArraySchema(arraySchema = @Schema(description = "Lessons in display order.", requiredMode = Schema.RequiredMode.REQUIRED))
        List<LessonContentDto> lessons
) {
}
