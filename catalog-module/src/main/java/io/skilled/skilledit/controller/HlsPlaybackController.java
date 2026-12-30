package io.skilled.skilledit.controller;

import io.skilled.skilledit.access.CourseViewer;
import io.skilled.skilledit.controller.api.HlsPlaybackApi;
import io.skilled.skilledit.service.serviceinterface.HlsPlaybackService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(HlsPlaybackService.BASE_PATH)
@RequiredArgsConstructor
public class HlsPlaybackController implements HlsPlaybackApi {

    private static final MediaType HLS = MediaType.parseMediaType(HLS_MEDIA_TYPE);

    private final HlsPlaybackService hlsPlaybackService;

    @Override
    @GetMapping("/{*path}")
    public ResponseEntity<String> getPlaylist(
            @PathVariable UUID lessonId,
            @PathVariable String path,
            @RequestHeader(name = "X-Instructor-Id", required = false) UUID instructorId,
            @RequestHeader(name = "X-Learner-Id", required = false) UUID learnerId) {
        String playlist = hlsPlaybackService.renderPlaylist(lessonId, path, resolveViewer(instructorId, learnerId));
        // Signed segment URLs expire, so neither the browser nor a proxy may keep this
        return ResponseEntity.ok()
                .contentType(HLS)
                .cacheControl(CacheControl.noStore())
                .body(playlist);
    }

    // Unlike the authoring endpoints there is no default-instructor fallback: video must never play anonymously.
    private static CourseViewer resolveViewer(UUID instructorId, UUID learnerId) {
        if ((instructorId == null) == (learnerId == null)) {
            throw new IllegalArgumentException("Send exactly one of the X-Instructor-Id or X-Learner-Id headers");
        }
        return instructorId != null ? CourseViewer.instructor(instructorId) : CourseViewer.learner(learnerId);
    }
}
