package io.skilled.skilledit.service.serviceimplementation;

import com.google.cloud.storage.Blob;
import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.HttpMethod;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageException;
import io.skilled.skilledit.dto.response.VideoUploadUrlResponse;
import io.skilled.skilledit.exception.UnsupportedVideoTypeException;
import io.skilled.skilledit.exception.VideoTooLargeException;
import io.skilled.skilledit.properties.GcpStorageProperties;
import io.skilled.skilledit.service.serviceinterface.VideoStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URL;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class VideoStorageServiceImpl implements VideoStorageService {

    private static final Map<String, String> ALLOWED_VIDEO_TYPES = Map.of(
            "video/mp4", ".mp4",
            "video/webm", ".webm",
            "video/quicktime", ".mov"
    );

    private final Storage storage;
    private final GcpStorageProperties gcpStorageProperties;

    @Override
    public VideoUploadUrlResponse generateVideoUploadUrl(UUID courseId, UUID sectionId,
                                                         String originalFilename, String contentType, long sizeBytes) {
        String normalizedContentType = normalizeVideoContentType(contentType);

        if (sizeBytes <= 0) {
            throw new IllegalArgumentException("Video size must be greater than 0 bytes");
        }
        long maxSizeBytes = getMaxVideoSizeBytes();
        if (sizeBytes > maxSizeBytes) {
            throw new VideoTooLargeException(sizeBytes, maxSizeBytes);
        }

        String extension = extractSafeExtension(originalFilename, normalizedContentType);
        String objectPath = videoUploadPrefix(courseId, sectionId) + UUID.randomUUID() + extension;

        Map<String, String> extHeaders = Map.of(
                "Content-Type", normalizedContentType,
                "x-goog-resumable", "start"
        );

        long durationMinutes = gcpStorageProperties.getStorage().getSignedUrlDurationMinutes();
        URL signedUrl = signResumableUploadUrl(objectPath, normalizedContentType, extHeaders, durationMinutes);

        log.debug("Generated resumable video upload url for object: {}", objectPath);

        return VideoUploadUrlResponse.builder()
                .signedUrl(signedUrl.toString())
                .objectPath(objectPath)
                .uploadMethod("RESUMABLE")
                .httpMethod("POST")
                .requiredHeaders(extHeaders)
                .requiredContentType(normalizedContentType)
                .maxSizeBytes(maxSizeBytes)
                .expiresInMinutes(durationMinutes)
                .build();
    }

    @Override
    public String videoUploadPrefix(UUID courseId, UUID sectionId) {
        return gcpStorageProperties.getStorage().getVideoPrefix() + courseId + "/" + sectionId + "/";
    }

    @Override
    public Blob getUploadedVideo(String objectPath) {
        requireVideoPath(objectPath);
        return storage.get(BlobId.of(bucketName(), objectPath));
    }

    @Override
    public void deleteVideo(String objectPath) {
        if (objectPath == null || objectPath.isBlank()) {
            return;
        }
        try {
            boolean deleted = storage.delete(BlobId.of(bucketName(), objectPath));
            log.info("Delete video object {}: {}", objectPath, deleted ? "deleted" : "not found");
        } catch (StorageException ex) {
            log.warn("Failed to delete video object {}", objectPath, ex);
        }
    }

    @Override
    public long getMaxVideoSizeBytes() {
        return gcpStorageProperties.getStorage().getMaxVideoSizeBytes();
    }

    @Override
    public String normalizeVideoContentType(String contentType) {
        String normalized = contentType == null ? "" : contentType.trim().toLowerCase();
        if (!ALLOWED_VIDEO_TYPES.containsKey(normalized)) {
            throw new UnsupportedVideoTypeException(
                    "Unsupported video type: " + contentType + ". Allowed types: MP4, WEBM, MOV"
            );
        }
        return normalized;
    }

    private URL signResumableUploadUrl(String objectPath, String contentType,
                                       Map<String, String> extHeaders, long durationMinutes) {
        BlobInfo blobInfo = BlobInfo.newBuilder(bucketName(), objectPath)
                .setContentType(contentType)
                .build();
        return storage.signUrl(
                blobInfo,
                durationMinutes,
                TimeUnit.MINUTES,
                Storage.SignUrlOption.httpMethod(HttpMethod.POST),
                Storage.SignUrlOption.withExtHeaders(extHeaders),
                Storage.SignUrlOption.withV4Signature());
    }

    private void requireVideoPath(String objectPath) {
        String prefix = gcpStorageProperties.getStorage().getVideoPrefix();
        if (objectPath == null || !objectPath.startsWith(prefix)) {
            throw new IllegalArgumentException("Invalid video path format: " + objectPath);
        }
    }

    private String extractSafeExtension(String filename, String contentType) {
        if (filename != null && filename.contains(".")) {
            String ext = filename.substring(filename.lastIndexOf(".")).toLowerCase();
            if (ext.matches("\\.(mp4|webm|mov)")) {
                return ext;
            }
        }
        return ALLOWED_VIDEO_TYPES.get(contentType);
    }

    private String bucketName() {
        return gcpStorageProperties.getStorage().getBucketName();
    }
}
