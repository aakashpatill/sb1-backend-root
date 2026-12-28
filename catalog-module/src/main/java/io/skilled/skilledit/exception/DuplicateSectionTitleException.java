package io.skilled.skilledit.exception;


public class DuplicateSectionTitleException extends ResourceConflictException {
    public DuplicateSectionTitleException(String message) {
        super("Duplicate section name:" + message);
    }
}
