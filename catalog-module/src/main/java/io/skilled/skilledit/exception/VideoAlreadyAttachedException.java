package io.skilled.skilledit.exception;

public class VideoAlreadyAttachedException extends ResourceConflictException {
    public VideoAlreadyAttachedException(String objectPath) {
        super("Video " + objectPath + " is already attached to a lesson");
    }
}
