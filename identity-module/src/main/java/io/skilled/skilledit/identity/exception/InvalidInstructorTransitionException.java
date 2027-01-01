package io.skilled.skilledit.identity.exception;

import org.springframework.http.HttpStatus;

/** The instructor status change is not allowed from the current status (409). */
public class InvalidInstructorTransitionException extends IdentityException {
    public InvalidInstructorTransitionException(String detail) {
        super(HttpStatus.CONFLICT, "Resource Conflict", detail);
    }
}
