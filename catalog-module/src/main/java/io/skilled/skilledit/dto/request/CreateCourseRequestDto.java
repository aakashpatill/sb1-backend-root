package io.skilled.skilledit.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

@Schema(name = "CreateCourseRequest", description = "A new course. It is created in `DRAFT` status.")
public record CreateCourseRequestDto(

        @Schema(description = "Course title, unique across all courses (case-insensitive). The URL slug is derived from it.",
                example = "Spring Boot from Zero to Production", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "Course title is required")
        @Size(max = 255, message = "Course title cannot exceed 255 characters")
        String title,

        @Schema(description = "ID of an existing category.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "Category Id is required")
        UUID categoryId,

        @Schema(description = "One-line summary shown on course cards.", example = "Build and ship a production-ready REST API.")
        @Size(max = 250, message = "Short description cannot exceed 250 characters")
        String shortDescription,

        @Schema(description = "Full course description.", example = "In this course you will build a complete backend with Spring Boot, PostgreSQL and Docker.")
        String description,

        @Schema(description = "`objectPath` of an already-uploaded thumbnail, as returned by `GET /api/v1/courses/upload-url`. "
                + "Must start with `thumbnails/` and the file must exist in storage.",
                example = "thumbnails/7c9e6679-7425-40de-944b-e07fc1f90ae7.jpg")
        String thumbnailUrl
) {
}
