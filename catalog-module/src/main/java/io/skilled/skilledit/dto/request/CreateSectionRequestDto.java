package io.skilled.skilledit.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(name = "CreateSectionRequest", description = "A new section. It is added at the end of the course's curriculum.")
public record CreateSectionRequestDto(

        @Schema(description = "Section title, unique within the course (case-insensitive).", example = "Getting Started",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "Section title is required")
        @Size(max = 255, message = "Section title cannot exceed 255 characters")
        String title
) {
}
