package io.skilled.skilledit.transcode;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.UUID;

/**
 * Message the worker publishes to video-transcode-events-dev.
 * hlsManifestUrl is the object key inside the HLS bucket: {courseId}/{sectionId}/{lessonId}/master.m3u8
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TranscodeEventPayload(
        UUID courseId,
        UUID lessonId,
        String status,
        String hlsManifestUrl,
        Integer durationSeconds,
        String errorMessage
) {
    public static final String STATUS_READY = "READY";
    public static final String STATUS_FAILED = "FAILED";

    public boolean isReady() {
        return STATUS_READY.equals(status);
    }

    public boolean isFailed() {
        return STATUS_FAILED.equals(status);
    }
}
