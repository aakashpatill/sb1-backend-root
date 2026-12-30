package io.skilled.skilledit.dto.response;

import io.skilled.skilledit.internal.CourseStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(name = "Course", description = "A course and its publishing state.")
public record CourseResponseDto(
        @Schema(description = "Course ID.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6",
                accessMode = Schema.AccessMode.READ_ONLY, requiredMode = Schema.RequiredMode.REQUIRED)
        UUID courseId,

        @Schema(description = "ID of the instructor who owns the course.", example = "00000000-0000-0000-0000-000000000001",
                accessMode = Schema.AccessMode.READ_ONLY, requiredMode = Schema.RequiredMode.REQUIRED)
        UUID instructorId,

        @Schema(description = "Category ID.", example = "5b1c2d3e-4f5a-6b7c-8d9e-0f1a2b3c4d5e", requiredMode = Schema.RequiredMode.REQUIRED)
        UUID categoryId,

        @Schema(description = "Category name, for display.", example = "Web Development", accessMode = Schema.AccessMode.READ_ONLY)
        String categoryName,

        @Schema(description = "Course title.", example = "Spring Boot from Zero to Production", requiredMode = Schema.RequiredMode.REQUIRED)
        String title,

        @Schema(description = "One-line summary.", example = "Build and ship a production-ready REST API.")
        String shortDescription,

        @Schema(description = "Full description.", example = "In this course you will build a complete backend with Spring Boot, PostgreSQL and Docker.")
        String description,

        @Schema(description = "URL-safe identifier derived from the title; a numeric suffix is added if it is taken.",
                example = "spring-boot-from-zero-to-production", accessMode = Schema.AccessMode.READ_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED)
        String slug,

        @Schema(description = "Short-lived signed URL to view the thumbnail (valid for 60 minutes). Absent when the course has no thumbnail.",
                format = "uri", example = "https://storage.googleapis.com/skilledit-thumbnails-dev/thumbnails/7c9e6679-7425-40de-944b-e07fc1f90ae7.jpg?X-Goog-Signature=...",
                accessMode = Schema.AccessMode.READ_ONLY)
        String thumbnailUrl,

        @Schema(accessMode = Schema.AccessMode.READ_ONLY, requiredMode = Schema.RequiredMode.REQUIRED)
        CourseStatus status,

        @Schema(description = "Number of sections in the course.", example = "0", accessMode = Schema.AccessMode.READ_ONLY)
        Integer totalSections,

        @Schema(description = "When the course was created (UTC).", example = "2026-12-29T10:15:30Z", accessMode = Schema.AccessMode.READ_ONLY)
        Instant createdAt,

        @Schema(description = "When the course was last changed (UTC).", example = "2026-12-29T10:15:30Z", accessMode = Schema.AccessMode.READ_ONLY)
        Instant updatedAt,

        @Schema(description = "When the course was last published (UTC). Absent while the course is a draft.",
                example = "2026-12-30T08:00:00Z", accessMode = Schema.AccessMode.READ_ONLY)
        Instant publishedAt
) {
}
