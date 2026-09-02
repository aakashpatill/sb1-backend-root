package io.skilled.skilledit.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateCourseRequestDto(

        @NotBlank(message = "Course title is required")
        @Size(max = 255, message = "Course title cannot exceed 255 characters")
        String title,

        @NotNull(message = "Category Id is required")
        UUID categoryId,

        @Size(max = 250, message = "Short description cannot exceed 250 characters")
        String shortDescription,

        String description,

        String thumbnailUrl
) {
}
