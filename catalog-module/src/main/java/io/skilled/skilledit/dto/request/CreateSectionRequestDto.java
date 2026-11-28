package io.skilled.skilledit.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSectionRequestDto(

        @NotBlank(message = "Section title is required")
        @Size(max = 255, message = "Section title cannot exceed 255 characters")
        String title
) {
}
