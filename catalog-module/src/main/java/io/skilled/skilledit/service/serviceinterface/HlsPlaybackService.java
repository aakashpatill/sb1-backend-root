package io.skilled.skilledit.service.serviceinterface;

import java.util.UUID;

/** Serves a lesson's HLS playlists from the private HLS bucket, with segment links signed. */
public interface HlsPlaybackService {

    String BASE_PATH = "/api/v1/lessons/{lessonId}/hls";
    String MASTER_PLAYLIST = "master.m3u8";

    /** Relative URL a player opens to preview the lesson. */
    static String playbackPath(UUID lessonId) {
        return BASE_PATH.replace("{lessonId}", lessonId.toString()) + "/" + MASTER_PLAYLIST;
    }

    /**
     * Returns the playlist at {@code relativePath} (relative to the lesson's master.m3u8 folder).
     * Links to other playlists stay relative, so they come back through this proxy; every other
     * link (segments, init segments, keys) becomes a signed GCS URL.
     */
    String renderPlaylist(UUID lessonId, String relativePath);
}
