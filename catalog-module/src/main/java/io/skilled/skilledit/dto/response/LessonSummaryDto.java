package io.skilled.skilledit.dto.response;

import io.skilled.skilledit.internal.LessonType;
import io.skilled.skilledit.internal.VideoStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(name = "LessonSummary", description = "A lesson inside a section.")
public record LessonSummaryDto(
        @Schema(description = "Lesson ID.", example = "1e2d3c4b-5a69-4788-97a6-b5c4d3e2f1a0", requiredMode = Schema.RequiredMode.REQUIRED)
        UUID lessonId,

        @Schema(description = "Lesson title.", example = "Installing the JDK", requiredMode = Schema.RequiredMode.REQUIRED)
        String title,

        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        LessonType lessonType,

        @Schema(description = "Position within the section (1-based).", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        Integer displayOrder,

        @Schema(description = "Video processing state. Set only for `VIDEO` lessons.")
        VideoStatus videoStatus,

        @Schema(description = "Video length in seconds, known once the video is `READY`.", example = "754")
        Integer durationSeconds,

        @Schema(description = "Why transcoding failed. Set only when `videoStatus` is `FAILED`.", example = "Unsupported codec")
        String transcodeErrorMessage,

        @Schema(description = "HLS playlist URL for a quick preview, relative to the API host. "
                + "Set only for `VIDEO` lessons whose `videoStatus` is `READY`.",
                example = "/api/v1/lessons/1e2d3c4b-5a69-4788-97a6-b5c4d3e2f1a0/hls/master.m3u8")
        String hlsPlaybackUrl
) {
}
