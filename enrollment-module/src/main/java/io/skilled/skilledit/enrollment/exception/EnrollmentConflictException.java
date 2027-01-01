package io.skilled.skilledit.enrollment.exception;

import io.skilled.skilledit.exception.ResourceConflictException;

/** The request does not fit the enrollment's current status (409). */
public class EnrollmentConflictException extends ResourceConflictException {
    public EnrollmentConflictException(String message) {
        super(message);
    }
}
