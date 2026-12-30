package io.skilled.skilledit.dto.response;

import io.skilled.skilledit.internal.CourseStatus;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.UUID;

@Schema(name = "CourseContent", description = """
        A course as a learner sees it: details plus the full curriculum with lesson content.
        Returned by `previewCourse` (the owning instructor, any status) and `getCourseContent` (an enrolled
        learner, published courses only); both have the same shape.""")
public record CourseContentDto(
        @Schema(description = "Course ID.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6", requiredMode = Schema.RequiredMode.REQUIRED)
        UUID courseId,

        @Schema(description = "Course title.", example = "Spring Boot from Zero to Production", requiredMode = Schema.RequiredMode.REQUIRED)
        String title,

        @Schema(description = "One-line summary.", example = "Build and ship a production-ready REST API.")
        String shortDescription,

        @Schema(description = "Full description.", example = "In this course you will build a complete backend with Spring Boot, PostgreSQL and Docker.")
        String description,

        @Schema(description = "URL-safe identifier.", example = "spring-boot-from-zero-to-production", requiredMode = Schema.RequiredMode.REQUIRED)
        String slug,

        @Schema(description = "Short-lived signed URL to view the thumbnail (valid for 60 minutes). Absent when the course has no thumbnail.",
                format = "uri", example = "https://storage.googleapis.com/skilledit-thumbnails-dev/thumbnails/7c9e6679-7425-40de-944b-e07fc1f90ae7.jpg?X-Goog-Signature=...")
        String thumbnailUrl,

        @Schema(description = "Category name, for display.", example = "Web Development")
        String categoryName,

        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        CourseStatus status,

        @Schema(description = "`true` when the owning instructor is previewing; `false` for a learner.", example = "true",
                requiredMode = Schema.RequiredMode.REQUIRED)
        boolean preview,

        @Schema(description = "Number of sections.", example = "4", requiredMode = Schema.RequiredMode.REQUIRED)
        int totalSections,

        @Schema(description = "Number of lessons across all sections.", example = "23", requiredMode = Schema.RequiredMode.REQUIRED)
        int totalLessons,

        @Schema(description = "Sum of the lessons' `durationSeconds`.", example = "15840", requiredMode = Schema.RequiredMode.REQUIRED)
        long totalDurationSeconds,

        @ArraySchema(arraySchema = @Schema(description = "Sections in display order.", requiredMode = Schema.RequiredMode.REQUIRED))
        List<SectionContentDto> sections
) {
}
