package io.skilled.skilledit.exception;

public class DuplicateCourseTitleException extends ResourceConflictException {
    public DuplicateCourseTitleException(String title) {
        super("Course already exists with title: '" + title + "'");
    }
}
