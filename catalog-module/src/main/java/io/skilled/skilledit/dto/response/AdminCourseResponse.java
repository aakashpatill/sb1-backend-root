package io.skilled.skilledit.dto.response;

import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.internal.CourseStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(name = "AdminCourse", description = "A course as admins see it in the course list.")
public record AdminCourseResponse(
        @Schema(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6", requiredMode = Schema.RequiredMode.REQUIRED)
        UUID courseId,

        @Schema(example = "Spring Boot from Zero to Production", requiredMode = Schema.RequiredMode.REQUIRED)
        String title,

        @Schema(example = "spring-boot-from-zero-to-production", requiredMode = Schema.RequiredMode.REQUIRED)
        String slug,

        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        CourseStatus status,

        @Schema(description = "Owning instructor.", example = "00000000-0000-0000-0000-000000000001",
                requiredMode = Schema.RequiredMode.REQUIRED)
        UUID instructorId,

        @Schema(example = "Web Development")
        String categoryName,

        @Schema(example = "4")
        Integer totalSections,

        @Schema(example = "2026-12-29T10:15:30Z")
        Instant createdAt,

        @Schema(example = "2026-12-30T08:00:00Z")
        Instant publishedAt
) {
    public static AdminCourseResponse from(Course c) {
        return new AdminCourseResponse(c.getCourseId(), c.getTitle(), c.getSlug(), c.getStatus(), c.getInstructorId(),
                c.getCategory() == null ? null : c.getCategory().getCategoryName(), c.getTotalSections(),
                c.getCreatedAt(), c.getPublishedAt());
    }
}
