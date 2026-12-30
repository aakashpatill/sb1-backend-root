package io.skilled.skilledit.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(name = "QuizOptionContent", description = "One answer option. Whether it is correct is not exposed.")
public record QuizOptionContentDto(
        @Schema(description = "Option ID.", example = "8a7b6c5d-4e3f-4a2b-9c1d-0e9f8a7b6c5d", requiredMode = Schema.RequiredMode.REQUIRED)
        UUID optionId,

        @Schema(description = "Option text.", example = "final", requiredMode = Schema.RequiredMode.REQUIRED)
        String optionText
) {
}
