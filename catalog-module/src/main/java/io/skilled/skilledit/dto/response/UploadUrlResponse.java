package io.skilled.skilledit.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UploadUrlResponse {
    private String signedUrl;
    private String objectPath;
    private String requiredContentType;
    private long expiresInMinutes;
}
