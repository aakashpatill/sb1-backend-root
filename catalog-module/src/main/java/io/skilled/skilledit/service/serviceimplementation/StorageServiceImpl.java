package io.skilled.skilledit.service.serviceimplementation;


import com.google.cloud.storage.*;
import io.skilled.skilledit.dto.response.UploadUrlResponse;
import io.skilled.skilledit.properties.GcpStorageProperties;
import io.skilled.skilledit.service.serviceinterface.StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URL;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class StorageServiceImpl implements StorageService {

    private final Storage storage;
    private final GcpStorageProperties gcpStorageProperties;

    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp"
    );

    @Override
    public UploadUrlResponse generateThumbnailUploadUrl( String originalFilename, String contentType){
        String normalizedContentType = contentType.trim().toLowerCase();

        if (!ALLOWED_IMAGE_TYPES.contains(normalizedContentType)){
            throw new IllegalArgumentException(
                    "Unsupported file type: " + contentType + ". Allowed types: JPEG, PNG, WEBP"
            );
        }

        String extension = extractSafeExtension(originalFilename, normalizedContentType);
        String objectPath = gcpStorageProperties.getStorage().getThumbnailPrefix()
                + UUID.randomUUID()
                + extension;

        String bucketName = gcpStorageProperties.getStorage().getBucketName();
        long durationMinutes = gcpStorageProperties.getStorage().getSignedUrlDurationMinutes();

        BlobInfo blobInfo = BlobInfo.newBuilder(bucketName,objectPath)
                .setContentType(normalizedContentType)
                .build();

        Map<String, String> extensionHeaders = Map.of("Content-Type", normalizedContentType);

        URL signedUrl = storage.signUrl(
                blobInfo,
                durationMinutes,
                TimeUnit.MINUTES,
                Storage.SignUrlOption.httpMethod(HttpMethod.PUT),
                Storage.SignUrlOption.withExtHeaders(extensionHeaders),
                Storage.SignUrlOption.withV4Signature()
        );

        log.debug("Generated signed upload url for object: {}", objectPath);

        return UploadUrlResponse.builder()
                .signedUrl(signedUrl.toString())
                .objectPath(objectPath)
                .requiredContentType(normalizedContentType)
                .expiresInMinutes(durationMinutes)
                .build();
    }

    @Override
    public void validateThumbnailExits(String objectPath) {
        if (objectPath == null || objectPath.isBlank()) {
            return;
        }

        String expectedPrefix = gcpStorageProperties.getStorage().getThumbnailPrefix();
        if(!objectPath.startsWith(expectedPrefix)){
            throw new IllegalArgumentException("Invalid thumbnail path format: " + objectPath);
        }

        String bucketName = gcpStorageProperties.getStorage().getBucketName();
        Blob blob = storage.get(BlobId.of(bucketName, objectPath));

        if (blob == null || !blob.exists() || blob.getSize() == 0) {
            throw new IllegalArgumentException(
                    "Thumbnail file not found in storage. Please re upload the image before creating course"
            );
        }
    }


    @Override
    public String generateThumbnailReadUrl(String objectPath) {
        if (objectPath == null || objectPath.isBlank()){
            return null;
        }

        if (objectPath.startsWith("http://") || objectPath.startsWith("https://")){
            return objectPath;
        }

        String bucketName = gcpStorageProperties.getStorage().getBucketName();
        long readDurationMinutes = gcpStorageProperties.getStorage().getReadUrlDurationMinutes();

        BlobInfo blobInfo  = BlobInfo.newBuilder(bucketName, objectPath).build();

        URL readUrl = storage.signUrl(
                blobInfo,
                readDurationMinutes,
                TimeUnit.MINUTES,
                Storage.SignUrlOption.httpMethod(HttpMethod.GET),
                Storage.SignUrlOption.withV4Signature()
        );

        return readUrl.toString();
    }


    private String extractSafeExtension(String filename, String contentType) {
        if (filename != null && filename.contains(".")){
            String ext = filename.substring(filename.lastIndexOf(".")).toLowerCase();
            if (ext.matches("\\.(jpg|jpeg|png|webp)")){
                return ext;
            }
        }

        return switch (contentType){
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> ".jpg";
        };
    }
}
