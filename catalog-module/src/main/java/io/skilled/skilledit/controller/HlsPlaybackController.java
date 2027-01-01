package io.skilled.skilledit.controller;

import io.skilled.skilledit.controller.api.HlsPlaybackApi;
import io.skilled.skilledit.security.AuthenticatedUser;
import io.skilled.skilledit.security.CurrentUser;
import io.skilled.skilledit.service.serviceinterface.HlsPlaybackService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
            @CurrentUser(required = false) AuthenticatedUser user) {
        // Anonymous callers can only play preview lessons; CourseAccessPolicy.requireCanStream decides from the course
        String playlist = hlsPlaybackService.renderPlaylist(lessonId, path, user == null ? null : user.userId());
        // Signed segment URLs expire, so neither the browser nor a proxy may keep this
        return ResponseEntity.ok()
                .contentType(HLS)
                .cacheControl(CacheControl.noStore())
                .body(playlist);
    }

}
