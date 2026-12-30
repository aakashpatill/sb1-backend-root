package io.skilled.skilledit.exception;

public class HlsAssetNotFoundException extends ResourceNotFoundException {
    public HlsAssetNotFoundException(String objectKey) {
        super("HLS asset not found: " + objectKey);
    }
}
