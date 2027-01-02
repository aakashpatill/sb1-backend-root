package io.skilled.skilledit.identity.exception;

import org.springframework.http.HttpStatus;

/** The account status change is not allowed (409). */
public class InvalidAccountTransitionException extends IdentityException {
    public InvalidAccountTransitionException(String detail) {
        super(HttpStatus.CONFLICT, "Resource Conflict", detail);
    }
}
