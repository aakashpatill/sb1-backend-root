package io.skilled.skilledit.controller.api;

import io.skilled.skilledit.dto.request.CreateCourseRequestDto;
import io.skilled.skilledit.dto.response.CourseContentDto;
import io.skilled.skilledit.dto.response.CourseResponseDto;
import io.skilled.skilledit.dto.response.UploadUrlResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;

import java.util.UUID;

import static io.skilled.skilledit.openapi.OpenApiComponents.*;

/** OpenAPI documentation for {@code /api/v1/courses}. Routing lives in CourseController. */
@Tag(name = TAG_COURSES)
public interface CourseApi {

    @Operation(operationId = "createCourse", summary = "Create a course",
            description = """
                    Creates a course in `DRAFT` status, owned by the calling instructor.

                    To attach a thumbnail, first upload it with `createThumbnailUploadUrl`, then send its
                    `objectPath` as `thumbnailUrl`. Titles are unique, ignoring case.""")
    @ApiResponse(responseCode = "201", description = "Course created.")
    @ApiResponse(responseCode = "400", ref = REF_VALIDATION_FAILED)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = REF_CONFLICT)
    ResponseEntity<CourseResponseDto> createCourse(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "The course to create.", required = true)
            @Valid CreateCourseRequestDto requestDto,
            @Parameter(in = ParameterIn.HEADER, name = INSTRUCTOR_ID_HEADER, description = INSTRUCTOR_ID_DESCRIPTION,
                    example = INSTRUCTOR_ID_EXAMPLE) UUID instructorId);

    @Operation(operationId = "publishCourse", summary = "Publish a course",
            description = """
                    Moves a `DRAFT` course to `PUBLISHED`. Publishing an already published course changes nothing and returns it.

                    The course must have at least one section, every section at least one lesson, and every
                    video lesson must be `READY`. Otherwise the `409` body lists every violation, so all of
                    them can be shown at once.""")
    @ApiResponse(responseCode = "200", description = "The published course.")
    @ApiResponse(responseCode = "400", ref = REF_BAD_REQUEST)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = REF_PUBLISH_VALIDATION_FAILED)
    ResponseEntity<CourseResponseDto> publishCourse(
            @Parameter(description = "Course ID.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") UUID courseId,
            @Parameter(in = ParameterIn.HEADER, name = INSTRUCTOR_ID_HEADER, description = INSTRUCTOR_ID_DESCRIPTION,
                    example = INSTRUCTOR_ID_EXAMPLE) UUID instructorId);

    @Operation(operationId = "unpublishCourse", summary = "Unpublish a course",
            description = "Moves a `PUBLISHED` course back to `DRAFT`. Unpublishing a draft changes nothing and returns it. "
                    + "`ARCHIVED` courses are rejected with `409`.")
    @ApiResponse(responseCode = "200", description = "The course, now a draft.")
    @ApiResponse(responseCode = "400", ref = REF_BAD_REQUEST)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = REF_CONFLICT)
    ResponseEntity<CourseResponseDto> unpublishCourse(
            @Parameter(description = "Course ID.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") UUID courseId,
            @Parameter(in = ParameterIn.HEADER, name = INSTRUCTOR_ID_HEADER, description = INSTRUCTOR_ID_DESCRIPTION,
                    example = INSTRUCTOR_ID_EXAMPLE) UUID instructorId);

    @Operation(operationId = "getCourse", summary = "Get a course",
            description = "Returns one course by its ID. Only `PUBLISHED` courses are returned, except to their "
                    + "owning instructor, who sees every status; any other course is `404`. "
                    + "`thumbnailUrl` is a fresh signed URL valid for 60 minutes.")
    @ApiResponse(responseCode = "200", description = "The course.")
    @ApiResponse(responseCode = "400", ref = REF_BAD_REQUEST)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    ResponseEntity<CourseResponseDto> getCourseById(
            @Parameter(description = "Course ID.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") UUID courseId,
            @Parameter(in = ParameterIn.HEADER, name = INSTRUCTOR_ID_HEADER, description = VIEWER_INSTRUCTOR_ID_DESCRIPTION,
                    example = INSTRUCTOR_ID_EXAMPLE) UUID instructorId);

    @Operation(operationId = "previewCourse", summary = "Preview a course as a learner",
            description = """
                    Returns the course with its full curriculum and lesson content, exactly as an enrolled
                    learner gets it from `getCourseContent`, but in any status (including `DRAFT`) and with
                    `preview: true`. Only the owning instructor may call it.

                    Video lessons that have not finished processing are listed with `available: false`.
                    To play a video, open `hlsPlaybackUrl` and send the same `X-Instructor-Id` header on
                    playlist requests.""")
    @ApiResponse(responseCode = "200", description = "The course as a learner sees it.")
    @ApiResponse(responseCode = "400", ref = REF_BAD_REQUEST)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    ResponseEntity<CourseContentDto> previewCourse(
            @Parameter(description = "Course ID.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") UUID courseId,
            @Parameter(in = ParameterIn.HEADER, name = INSTRUCTOR_ID_HEADER, description = INSTRUCTOR_ID_DESCRIPTION,
                    example = INSTRUCTOR_ID_EXAMPLE) UUID instructorId);

    @Operation(operationId = "getCourseContent", summary = "Get a course's content as an enrolled learner",
            description = """
                    Returns the course with its full curriculum and lesson content for an enrolled learner.
                    The course must be `PUBLISHED` (or `ARCHIVED`); a `DRAFT` course is reported as `404`.
                    A learner who is not enrolled gets `403`. Correct quiz answers are never included.

                    To play a video, open `hlsPlaybackUrl` and send the same `X-Learner-Id` header on
                    playlist requests.""")
    @ApiResponse(responseCode = "200", description = "The course content.")
    @ApiResponse(responseCode = "400", ref = REF_BAD_REQUEST)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    ResponseEntity<CourseContentDto> getCourseContent(
            @Parameter(description = "Course ID.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") UUID courseId,
            @Parameter(in = ParameterIn.HEADER, name = LEARNER_ID_HEADER, description = LEARNER_ID_DESCRIPTION,
                    required = true, example = LEARNER_ID_EXAMPLE) UUID learnerId);

    @Operation(operationId = "createThumbnailUploadUrl", summary = "Get a thumbnail upload URL",
            description = """
                    Returns a signed URL (valid for 15 minutes) to upload a course thumbnail straight to storage.
                    `PUT` the image to `signedUrl` with `Content-Type: {requiredContentType}`, then send
                    `objectPath` as `thumbnailUrl` in `createCourse`. Allowed types: JPEG, PNG, WEBP.""")
    @ApiResponse(responseCode = "200", description = "Signed upload URL.")
    @ApiResponse(responseCode = "400", ref = REF_BAD_REQUEST)
    ResponseEntity<UploadUrlResponse> getUploadUrl(
            @Parameter(description = "Original file name; only a `.jpg`, `.jpeg`, `.png` or `.webp` extension is kept.",
                    required = true, example = "cover.jpg")
            @NotBlank(message = "filename is required") String fileName,
            @Parameter(description = "MIME type of the image.", required = true, example = "image/jpeg",
                    schema = @Schema(allowableValues = {"image/jpeg", "image/png", "image/webp"}))
            @NotBlank(message = "contentType is required") String contentType);
}
