package io.skilled.skilledit.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.Map;

@Data
@Builder
@Schema(name = "VideoUploadUrl", description = """
        A signed URL that starts a resumable upload to storage:
        1. `POST {signedUrl}` with exactly `requiredHeaders` and an empty body. Storage answers `201` with a
           session URI in its `Location` header.
        2. `PUT` the video bytes to that session URI (in chunks if you like).
        3. Call `createVideoLesson` with `objectPath`.""")
public class VideoUploadUrlResponse {
    @Schema(description = "V4 signed URL that starts the resumable upload session.", format = "uri",
            example = "https://storage.googleapis.com/skilledit-raw-videos-dev/3fa85f64-5717-4562-b3fc-2c963f66afa6/9b2d7f1e-3c4a-4e5b-8f6a-1d2c3b4a5e6f/7c9e6679-7425-40de-944b-e07fc1f90ae7.mp4?X-Goog-Signature=...",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String signedUrl;

    @Schema(description = "Where the video will be stored. Send it to `createVideoLesson` once the upload is done.",
            example = "3fa85f64-5717-4562-b3fc-2c963f66afa6/9b2d7f1e-3c4a-4e5b-8f6a-1d2c3b4a5e6f/7c9e6679-7425-40de-944b-e07fc1f90ae7.mp4",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String objectPath;

    @Schema(description = "Upload protocol.", example = "RESUMABLE", allowableValues = {"RESUMABLE"},
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String uploadMethod;

    @Schema(description = "HTTP method for the call to `signedUrl`.", example = "POST", allowableValues = {"POST"},
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String httpMethod;

    @Schema(description = "Headers the call to `signedUrl` must send exactly; the signature covers them.",
            example = "{\"Content-Type\": \"video/mp4\", \"x-goog-resumable\": \"start\"}",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Map<String, String> requiredHeaders;

    @Schema(description = "Normalized MIME type of the video.", example = "video/mp4", requiredMode = Schema.RequiredMode.REQUIRED)
    private String requiredContentType;

    @Schema(description = "Largest allowed video size, in bytes.", example = "1073741824", requiredMode = Schema.RequiredMode.REQUIRED)
    private long maxSizeBytes;

    @Schema(description = "Minutes until `signedUrl` expires.", example = "15", requiredMode = Schema.RequiredMode.REQUIRED)
    private long expiresInMinutes;
}
