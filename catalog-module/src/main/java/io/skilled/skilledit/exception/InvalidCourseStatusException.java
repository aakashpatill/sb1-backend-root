package io.skilled.skilledit.exception;

/** The requested status change is not allowed from the course's current status (409). */
public class InvalidCourseStatusException extends ResourceConflictException {
    public InvalidCourseStatusException(String message) {
        super(message);
    }
}
