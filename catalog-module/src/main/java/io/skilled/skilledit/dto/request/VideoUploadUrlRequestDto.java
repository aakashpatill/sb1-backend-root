package io.skilled.skilledit.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Schema(name = "VideoUploadUrlRequest", description = "The video the client is about to upload.")
public record VideoUploadUrlRequestDto(
        @Schema(description = "Original file name. Only its extension is kept (`.mp4`, `.webm` or `.mov`).",
                example = "lesson-01.mp4", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "fileName is required") String fileName,

        @Schema(description = "MIME type of the video.", example = "video/mp4",
                allowableValues = {"video/mp4", "video/webm", "video/quicktime"},
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "contentType is required") String contentType,

        @Schema(description = "File size in bytes (at most 1 GiB).", example = "52428800",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "sizeBytes is required")
        @Positive(message = "sizeBytes must be greater than 0")
        @Max(value = 1_073_741_824L, message = "Video cannot exceed 1 GB") Long sizeBytes
) {
}
