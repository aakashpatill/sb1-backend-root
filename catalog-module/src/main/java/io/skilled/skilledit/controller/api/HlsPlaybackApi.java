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

                    Every playlist request must send exactly one of `X-Instructor-Id` (the owning instructor, any
                    course status) or `X-Learner-Id` (an enrolled learner, published courses only): the same
                    rules as `previewCourse` / `getCourseContent`. In Shaka Player, add the header with a
                    request filter for `MANIFEST` requests only.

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
                    description = "ID of the owning instructor, when previewing. Send this or `X-Learner-Id`.",
                    example = INSTRUCTOR_ID_EXAMPLE) UUID instructorId,
            @Parameter(in = ParameterIn.HEADER, name = LEARNER_ID_HEADER,
                    description = "ID of an enrolled learner. Send this or `X-Instructor-Id`.",
                    example = LEARNER_ID_EXAMPLE) UUID learnerId);
}
