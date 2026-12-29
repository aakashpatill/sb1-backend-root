package io.skilled.skilledit.transcode;

public class TranscodeLaunchException extends RuntimeException {
    public TranscodeLaunchException(String message) {
        super(message);
    }

    public TranscodeLaunchException(String message, Throwable cause) {
        super(message, cause);
    }
}
