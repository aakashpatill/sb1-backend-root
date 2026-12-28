package io.skilled.skilledit.exception;

import lombok.Getter;

@Getter
public class VideoTooLargeException extends RuntimeException {
    private final long maxSizeBytes;

    public VideoTooLargeException(long sizeBytes, long maxSizeBytes) {
        super("Video size " + sizeBytes + " bytes exceeds the maximum of " + maxSizeBytes + " bytes");
        this.maxSizeBytes = maxSizeBytes;
    }
}
