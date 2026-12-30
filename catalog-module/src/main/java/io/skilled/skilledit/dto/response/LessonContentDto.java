package io.skilled.skilledit.dto.response;

import io.skilled.skilledit.internal.LessonType;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.UUID;

@Schema(name = "LessonContent", description = """
        A lesson as a learner sees it. Only the content field for its `lessonType` is set:
        `hlsPlaybackUrl` (VIDEO), `bodyText` (TEXT), `youtubeUrl` (YOUTUBE) or `quizQuestions` (QUIZ).""")
public record LessonContentDto(
        @Schema(description = "Lesson ID.", example = "1e2d3c4b-5a69-4788-97a6-b5c4d3e2f1a0", requiredMode = Schema.RequiredMode.REQUIRED)
        UUID lessonId,

        @Schema(description = "Lesson title.", example = "Installing the JDK", requiredMode = Schema.RequiredMode.REQUIRED)
        String title,

        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        LessonType lessonType,

        @Schema(description = "Position within the section (1-based).", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        Integer displayOrder,

        @Schema(description = "Lesson length in seconds, when known.", example = "754")
        Integer durationSeconds,

        @Schema(description = "Whether the lesson is a free preview.", example = "false", requiredMode = Schema.RequiredMode.REQUIRED)
        boolean isPreview,

        @Schema(description = "`false` when the content cannot be shown yet: a VIDEO lesson whose video has not finished processing.",
                example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
        boolean available,

        @Schema(description = "HLS playlist URL, relative to the API host. VIDEO lessons that are `available` only. "
                + "Requests to it must send the same `X-Instructor-Id` or `X-Learner-Id` header as this call.",
                example = "/api/v1/lessons/1e2d3c4b-5a69-4788-97a6-b5c4d3e2f1a0/hls/master.m3u8")
        String hlsPlaybackUrl,

        @Schema(description = "Lesson text. TEXT lessons only.", example = "Download the JDK from ...")
        String bodyText,

        @Schema(description = "YouTube video URL. YOUTUBE lessons only.", format = "uri", example = "https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        String youtubeUrl,

        @ArraySchema(arraySchema = @Schema(description = "Quiz questions in display order. QUIZ lessons only; correct answers are not included."))
        List<QuizQuestionContentDto> quizQuestions
) {
}
