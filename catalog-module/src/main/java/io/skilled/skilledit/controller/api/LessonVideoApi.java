package io.skilled.skilledit.controller.api;

import io.skilled.skilledit.dto.request.CreateVideoLessonRequestDto;
import io.skilled.skilledit.dto.request.VideoUploadUrlRequestDto;
import io.skilled.skilledit.dto.response.VideoLessonResponse;
import io.skilled.skilledit.dto.response.VideoUploadUrlResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

import java.util.UUID;

import static io.skilled.skilledit.openapi.OpenApiComponents.*;

/** OpenAPI documentation for {@code /api/v1/sections/{sectionId}/lessons/video}. Routing lives in LessonVideoController. */
@Tag(name = TAG_VIDEO_LESSONS)
public interface LessonVideoApi {

    @Operation(operationId = "createVideoUploadUrl", summary = "Start a video upload",
            description = """
                    Step 1 of adding a video lesson. Returns a signed URL (valid for 15 minutes) that starts a
                    resumable upload straight to storage; no lesson is created yet. See `VideoUploadUrl` for
                    how to upload. Allowed types: MP4, WEBM, MOV, up to 1 GiB. Only the course's instructor.""")
    @ApiResponse(responseCode = "200", description = "Signed URL that starts the upload.")
    @ApiResponse(responseCode = "400", ref = REF_VALIDATION_FAILED)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    @ApiResponse(responseCode = "413", ref = REF_PAYLOAD_TOO_LARGE)
    @ApiResponse(responseCode = "415", ref = REF_UNSUPPORTED_MEDIA_TYPE)
    ResponseEntity<VideoUploadUrlResponse> createUploadUrl(
            @Parameter(description = "Section ID.", example = "9b2d7f1e-3c4a-4e5b-8f6a-1d2c3b4a5e6f") UUID sectionId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "The video to upload.", required = true)
            VideoUploadUrlRequestDto dto,
            @Parameter(in = ParameterIn.HEADER, name = INSTRUCTOR_ID_HEADER, description = INSTRUCTOR_ID_DESCRIPTION,
                    example = INSTRUCTOR_ID_EXAMPLE) UUID instructorId);

    @Operation(operationId = "createVideoLesson", summary = "Create a video lesson",
            description = """
                    Last step of adding a video lesson, once the upload has finished. Checks the stored file and
                    creates the lesson at the end of the section with `videoStatus` `PROCESSING`, then starts
                    transcoding. Follow its progress with `listSections`.

                    If the stored file is too large or not a supported video, it is deleted and the request fails
                    with `413` or `415`. Only the course's instructor.""")
    @ApiResponse(responseCode = "201", description = "Lesson created; transcoding has started.")
    @ApiResponse(responseCode = "400", ref = REF_VALIDATION_FAILED)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = REF_CONFLICT)
    @ApiResponse(responseCode = "413", ref = REF_PAYLOAD_TOO_LARGE)
    @ApiResponse(responseCode = "415", ref = REF_UNSUPPORTED_MEDIA_TYPE)
    ResponseEntity<VideoLessonResponse> createVideoLesson(
            @Parameter(description = "Section ID.", example = "9b2d7f1e-3c4a-4e5b-8f6a-1d2c3b4a5e6f") UUID sectionId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "The lesson to create.", required = true)
            CreateVideoLessonRequestDto dto,
            @Parameter(in = ParameterIn.HEADER, name = INSTRUCTOR_ID_HEADER, description = INSTRUCTOR_ID_DESCRIPTION,
                    example = INSTRUCTOR_ID_EXAMPLE) UUID instructorId);
}
