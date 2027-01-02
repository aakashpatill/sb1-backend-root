package io.skilled.skilledit.identity.exception;

import org.springframework.http.HttpStatus;

/** No user with this ID (404). */
public class UserNotFoundException extends IdentityException {
    public UserNotFoundException(String detail) {
        super(HttpStatus.NOT_FOUND, "Resource Not Found", detail);
    }
}
