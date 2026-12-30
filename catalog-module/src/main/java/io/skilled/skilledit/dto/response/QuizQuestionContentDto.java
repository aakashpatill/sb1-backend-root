package io.skilled.skilledit.dto.response;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.UUID;

@Schema(name = "QuizQuestionContent", description = "A quiz question as a learner sees it, without the correct answer.")
public record QuizQuestionContentDto(
        @Schema(description = "Question ID.", example = "5d4c3b2a-1f0e-4d9c-8b7a-6f5e4d3c2b1a", requiredMode = Schema.RequiredMode.REQUIRED)
        UUID questionId,

        @Schema(description = "Question text.", example = "Which keyword declares a constant in Java?", requiredMode = Schema.RequiredMode.REQUIRED)
        String questionText,

        @Schema(description = "Question type.", example = "MCQ", allowableValues = {"MCQ", "TRUE_FALSE", "OPEN_ENDED"},
                requiredMode = Schema.RequiredMode.REQUIRED)
        String questionType,

        @Schema(description = "Position within the quiz (1-based).", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        Integer displayOrder,

        @ArraySchema(arraySchema = @Schema(description = "Answer options. Empty for OPEN_ENDED.", requiredMode = Schema.RequiredMode.REQUIRED))
        List<QuizOptionContentDto> options
) {
}
