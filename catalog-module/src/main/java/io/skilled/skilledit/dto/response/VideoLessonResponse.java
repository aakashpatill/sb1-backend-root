package io.skilled.skilledit.dto.response;

import io.skilled.skilledit.internal.VideoStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(name = "VideoLesson", description = "A video lesson that was just created. Transcoding has started.")
public record VideoLessonResponse(
        @Schema(description = "Lesson ID.", example = "1e2d3c4b-5a69-4788-97a6-b5c4d3e2f1a0",
                accessMode = Schema.AccessMode.READ_ONLY, requiredMode = Schema.RequiredMode.REQUIRED)
        UUID lessonId,

        @Schema(description = "ID of the section the lesson belongs to.", example = "9b2d7f1e-3c4a-4e5b-8f6a-1d2c3b4a5e6f",
                requiredMode = Schema.RequiredMode.REQUIRED)
        UUID sectionId,

        @Schema(description = "Lesson title.", example = "Installing the JDK", requiredMode = Schema.RequiredMode.REQUIRED)
        String title,

        @Schema(description = "Position within the section (1-based).", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        Integer displayOrder,

        @Schema(description = "`PROCESSING` right after creation.", requiredMode = Schema.RequiredMode.REQUIRED)
        VideoStatus videoStatus,

        @Schema(description = "Storage path of the uploaded raw video.",
                example = "3fa85f64-5717-4562-b3fc-2c963f66afa6/9b2d7f1e-3c4a-4e5b-8f6a-1d2c3b4a5e6f/7c9e6679-7425-40de-944b-e07fc1f90ae7.mp4",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String objectPath,

        @Schema(description = "Size of the uploaded video, in bytes.", example = "52428800", requiredMode = Schema.RequiredMode.REQUIRED)
        Long sizeBytes,

        @Schema(description = "MIME type of the uploaded video.", example = "video/mp4", requiredMode = Schema.RequiredMode.REQUIRED)
        String contentType
) {
}
