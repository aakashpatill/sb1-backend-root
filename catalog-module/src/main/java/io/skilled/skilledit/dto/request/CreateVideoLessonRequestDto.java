package io.skilled.skilledit.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateVideoLessonRequestDto(
        @NotBlank(message = "Lesson title is required")
        @Size(max = 255, message = "Lesson title cannot exceed 255 characters")
        String title,

        /** The objectPath returned by the upload-url call, after the upload has finished. */
        @NotBlank(message = "objectPath is required")
        String objectPath
) {
}
