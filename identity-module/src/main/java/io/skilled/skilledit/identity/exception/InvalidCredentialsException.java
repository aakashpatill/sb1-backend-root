package io.skilled.skilledit.identity.exception;

import org.springframework.http.HttpStatus;

/** Wrong email or password; deliberately does not say which (401). */
public class InvalidCredentialsException extends IdentityException {
    public InvalidCredentialsException(String detail) {
        super(HttpStatus.UNAUTHORIZED, "Invalid Credentials", detail);
    }
}
