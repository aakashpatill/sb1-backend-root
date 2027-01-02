package io.skilled.skilledit.controller.api;

import io.skilled.skilledit.dto.response.AdminCoursePage;
import io.skilled.skilledit.dto.response.CourseResponseDto;
import io.skilled.skilledit.internal.CourseStatus;
import io.skilled.skilledit.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

import java.util.UUID;

import static io.skilled.skilledit.openapi.OpenApiComponents.*;

/** OpenAPI documentation for {@code /api/v1/admin/courses}. Routing lives in AdminCourseController. */
@Tag(name = TAG_ADMIN)
@SecurityRequirement(name = BEARER_AUTH)
public interface AdminCourseApi {

    @Operation(operationId = "searchCourses", summary = "List all courses",
            description = "Admins only. Courses in any status, newest first. `q` matches the title (case ignored). "
                    + "`size` is capped at 100.")
    @ApiResponse(responseCode = "200", description = "One page of courses.")
    @ApiResponse(responseCode = "400", ref = REF_BAD_REQUEST)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    ResponseEntity<AdminCoursePage> searchCourses(
            @Parameter(description = "Text in the title.", example = "spring") String q,
            @Parameter(description = "Only courses in this status.", example = "PUBLISHED") CourseStatus status,
            @Parameter(description = "Only courses of this instructor.") UUID instructorId,
            @Parameter(description = "Zero-based page.", example = "0") int page,
            @Parameter(description = "Page size (1-100).", example = "20") int size);

    @Operation(operationId = "adminUnpublishCourse", summary = "Take a course down",
            description = "Admins only. `PUBLISHED` -> `DRAFT` whoever owns the course; already `DRAFT` is a no-op. "
                    + "Learners lose access until the instructor publishes it again.")
    @ApiResponse(responseCode = "200", description = "The updated course.")
    @ApiResponse(responseCode = "400", ref = REF_BAD_REQUEST)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = REF_CONFLICT)
    ResponseEntity<CourseResponseDto> unpublishCourse(
            @Parameter(description = "Course ID.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") UUID courseId,
            @Parameter(hidden = true) AuthenticatedUser admin);
}
