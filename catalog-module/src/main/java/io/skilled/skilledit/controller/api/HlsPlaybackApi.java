package io.skilled.skilledit.controller.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

import java.util.UUID;

import static io.skilled.skilledit.openapi.OpenApiComponents.*;

/** OpenAPI documentation for {@code /api/v1/lessons/{lessonId}/hls/**}. Routing lives in HlsPlaybackController. */
@Tag(name = TAG_PLAYBACK)
public interface HlsPlaybackApi {

    String HLS_MEDIA_TYPE = "application/vnd.apple.mpegurl";

    @Operation(operationId = "getHlsPlaylist", summary = "Get a lesson's HLS playlist",
            description = """
                    Serves the HLS playlists of a `READY` video lesson. Open `hlsPlaybackUrl` (from
                    `previewCourse`, `getCourseContent` or the sections list) in an HLS player.

                    Who may play: the owning instructor (any course status); anyone, even without a header, for a
                    preview lesson of a `PUBLISHED` course; an enrolled user for a `PUBLISHED` or `ARCHIVED`
                    course. The decision is made from the course, not from the caller's role, so an instructor
                    enrolled in another instructor's course can play it too. Send at most one of
                    `X-Instructor-Id` or `X-Learner-Id` to say who is calling. In Shaka Player, add the header
                    with a request filter for `MANIFEST` requests only.

                    Links to other playlists stay relative to this endpoint; segment links are signed GCS
                    URLs that expire after `gcp.storage.read-url-duration-minutes` and need no header.
                    Not cacheable.""")
    @ApiResponse(responseCode = "200", description = "The playlist.",
            content = @Content(mediaType = HLS_MEDIA_TYPE, schema = @Schema(type = "string")))
    @ApiResponse(responseCode = "400", ref = REF_BAD_REQUEST)
    @ApiResponse(responseCode = "403", ref = REF_FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = REF_NOT_FOUND)
    ResponseEntity<String> getPlaylist(
            @Parameter(description = "Lesson ID.", example = "1e2d3c4b-5a69-4788-97a6-b5c4d3e2f1a0") UUID lessonId,
            @Parameter(description = "Playlist path inside the lesson's HLS folder.", example = "master.m3u8")
            String path,
            @Parameter(in = ParameterIn.HEADER, name = INSTRUCTOR_ID_HEADER,
                    description = "ID of the caller, when previewing as the owning instructor. Send this or `X-Learner-Id`, not both.",
                    example = INSTRUCTOR_ID_EXAMPLE) UUID instructorId,
            @Parameter(in = ParameterIn.HEADER, name = LEARNER_ID_HEADER,
                    description = "ID of the caller, when watching as an enrolled learner. Send this or `X-Instructor-Id`, not both.",
                    example = LEARNER_ID_EXAMPLE) UUID learnerId);
}
