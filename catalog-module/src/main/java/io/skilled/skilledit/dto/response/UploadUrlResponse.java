package io.skilled.skilledit.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@Schema(name = "ThumbnailUploadUrl", description = """
        A signed URL to upload a course thumbnail straight to storage. Send the image bytes with
        `PUT {signedUrl}` and the header `Content-Type: {requiredContentType}`, then pass `objectPath`
        as `thumbnailUrl` when creating the course.""")
public class UploadUrlResponse {
    @Schema(description = "V4 signed URL that accepts one `PUT` of the image.", format = "uri",
            example = "https://storage.googleapis.com/skilledit-thumbnails-dev/thumbnails/7c9e6679-7425-40de-944b-e07fc1f90ae7.jpg?X-Goog-Algorithm=GOOG4-RSA-SHA256&X-Goog-Signature=...",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String signedUrl;

    @Schema(description = "Where the image will be stored. Send it as `thumbnailUrl` in `createCourse`.",
            example = "thumbnails/7c9e6679-7425-40de-944b-e07fc1f90ae7.jpg", requiredMode = Schema.RequiredMode.REQUIRED)
    private String objectPath;

    @Schema(description = "The `Content-Type` header the upload must send; the signature covers it.",
            example = "image/jpeg", requiredMode = Schema.RequiredMode.REQUIRED)
    private String requiredContentType;

    @Schema(description = "Minutes until `signedUrl` expires.", example = "15", requiredMode = Schema.RequiredMode.REQUIRED)
    private long expiresInMinutes;
}
