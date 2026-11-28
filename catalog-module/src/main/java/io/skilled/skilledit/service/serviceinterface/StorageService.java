package io.skilled.skilledit.service.serviceinterface;

import io.skilled.skilledit.dto.response.UploadUrlResponse;

public interface StorageService {
    UploadUrlResponse generateThumbnailUploadUrl( String originalFilename, String contentType);
    void validateThumbnailExits(String objectPath);
    String generateThumbnailReadUrl(String objectPath);
}
