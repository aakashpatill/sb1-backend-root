package io.skilled.skilledit.service.serviceinterface;

import com.google.cloud.storage.Blob;
import io.skilled.skilledit.dto.response.VideoUploadUrlResponse;

import java.util.UUID;

public interface VideoStorageService {
    VideoUploadUrlResponse generateVideoUploadUrl(UUID courseId, UUID sectionId,
                                                  String originalFilename, String contentType, long sizeBytes);

    /** Prefix that every upload URL issued for this section writes under. */
    String videoUploadPrefix(UUID courseId, UUID sectionId);

    /** Returns the uploaded object, or null if it does not exist. */
    Blob getUploadedVideo(String objectPath);

    /** Full URI of an object in the raw video bucket: gs://{bucket}/{objectPath}. */
    String toGcsUri(String objectPath);

    /** Deletes the object if present. Never throws. */
    void deleteVideo(String objectPath);

    long getMaxVideoSizeBytes();

    /** Trims and lowercases the type; throws UnsupportedVideoTypeException if not allowed. */
    String normalizeVideoContentType(String contentType);

    /** Reads an object from the HLS bucket; throws HlsAssetNotFoundException if it does not exist. */
    byte[] readHlsObject(String objectKey);

    /** Short-lived V4 signed GET URL for an object in the HLS bucket. Signed locally, no network call. */
    String signHlsReadUrl(String objectKey);
}
