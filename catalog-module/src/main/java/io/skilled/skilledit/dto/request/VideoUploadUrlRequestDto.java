package io.skilled.skilledit.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record VideoUploadUrlRequestDto(
        @NotBlank(message = "fileName is required") String fileName,
        @NotBlank(message = "contentType is required") String contentType,
        @NotNull(message = "sizeBytes is required")
        @Positive(message = "sizeBytes must be greater than 0")
        @Max(value = 1_073_741_824L, message = "Video cannot exceed 1 GB") Long sizeBytes
) {
}
