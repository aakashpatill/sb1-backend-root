package io.skilled.skilledit.service.serviceinterface;

import io.skilled.skilledit.domain.Lesson;
import io.skilled.skilledit.internal.LessonType;
import io.skilled.skilledit.internal.VideoStatus;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/** Serves a lesson's HLS playlists from the private HLS bucket, with segment links signed. */
public interface HlsPlaybackService {

    String BASE_PATH = "/api/v1/lessons/{lessonId}/hls";
    String MASTER_PLAYLIST = "master.m3u8";

    /** Relative URL a player opens to play the lesson. */
    static String playbackPath(UUID lessonId) {
        return BASE_PATH.replace("{lessonId}", lessonId.toString()) + "/" + MASTER_PLAYLIST;
    }

    /** A VIDEO lesson that finished transcoding and has an HLS manifest. */
    static boolean isPlayable(Lesson lesson) {
        return lesson.getLessonType() == LessonType.VIDEO
                && lesson.getVideoStatus() == VideoStatus.READY
                && lesson.getHlsManifestUrl() != null
                && lesson.getHlsManifestUrl().contains("/");
    }

    /** {@link #playbackPath} for a playable lesson, otherwise null. */
    static String playbackPathIfPlayable(Lesson lesson) {
        return isPlayable(lesson) ? playbackPath(lesson.getLessonId()) : null;
    }

    /**
     * Returns the playlist at {@code relativePath} (relative to the lesson's master.m3u8 folder), if
     * {@code userId} may stream the lesson (see
     * {@link io.skilled.skilledit.access.CourseAccessPolicy#requireCanStream}); {@code userId} is null for
     * anonymous callers. Links to other playlists stay relative, so they come back through this proxy;
     * every other link (segments, init segments, keys) becomes a signed GCS URL.
     */
    String renderPlaylist(UUID lessonId, String relativePath, @Nullable UUID userId);
}
