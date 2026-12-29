package io.skilled.skilledit.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(name = "CreateVideoLessonRequest", description = "Creates a video lesson from a video that has finished uploading.")
public record CreateVideoLessonRequestDto(
        @Schema(description = "Lesson title.", example = "Installing the JDK", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "Lesson title is required")
        @Size(max = 255, message = "Lesson title cannot exceed 255 characters")
        String title,

        /** The objectPath returned by the upload-url call, after the upload has finished. */
        @Schema(description = "The `objectPath` returned by the upload-URL call for this same section. The upload must be complete.",
                example = "3fa85f64-5717-4562-b3fc-2c963f66afa6/9b2d7f1e-3c4a-4e5b-8f6a-1d2c3b4a5e6f/7c9e6679-7425-40de-944b-e07fc1f90ae7.mp4",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "objectPath is required")
        String objectPath
) {
}
