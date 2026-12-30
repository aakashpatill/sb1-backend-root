package io.skilled.skilledit.properties;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.validation.annotation.Validated;

@Data
@Validated
@Configuration
@ConfigurationProperties(prefix = "gcp")
public class GcpStorageProperties {

    @NotBlank(message = "gcp.project-id must be configured")
    private String projectId;

    @Valid
    @NotNull
    private StorageConfig storage = new StorageConfig();

    @Data
    public static class StorageConfig {

        @NotBlank(message = "gcp.storage.bucket-name must be configured")
        private String bucketName;

        @NotBlank(message = "gcp.storage.video-bucket-name")
        private String videoBucketName;

        @NotBlank(message = "gcp.storage.hls-bucket-name must be configured")
        private String hlsBucketName;

        @NotNull(message = "gcp.storage.credentials-location must be configured")
        private Resource credentialsLocation;

        @Min(value = 1, message = "Signed url duration must be atleast 1")
        private long signedUrlDurationMinutes = 15;

        @NotBlank
        private String thumbnailPrefix = "thumbnails/";

        @Min(value = 1, message = "Read Url duration must be atleast 1 minute")
        private long readUrlDurationMinutes = 60;

        @Min(value = 1, message = "Max video size must be positive")
        private long maxVideoSizeBytes = 1_073_741_824L; // 1 GB

        /** TTL of the shared HLS playlist cache. Signed segment URLs inside must outlive it. */
        @Min(value = 1, message = "HLS playlist cache duration must be at least 1 minute")
        private long hlsPlaylistCacheMinutes = 10;

//        @Min(value = 1, message = "Video upload url duration must be at least 1 minute")
//        private long videoUploadUrlDurationMinutes = 60; // not needed in this case
    }
}
