package io.skilled.skilledit.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

@Data
@Builder
public class VideoUploadUrlResponse {
    private String signedUrl;
    private String objectPath;
    private String uploadMethod;
    private String httpMethod;
    private Map<String, String> requiredHeaders;
    private String requiredContentType;
    private long maxSizeBytes;
    private long expiresInMinutes;
}
