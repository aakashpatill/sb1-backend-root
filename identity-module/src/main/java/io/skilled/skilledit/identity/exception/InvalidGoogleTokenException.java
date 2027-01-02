package io.skilled.skilledit.identity.exception;

import org.springframework.http.HttpStatus;

/** The Google ID token could not be verified, or its email is not verified (401). */
public class InvalidGoogleTokenException extends IdentityException {
    public InvalidGoogleTokenException(String detail) {
        super(HttpStatus.UNAUTHORIZED, "Invalid Google Token", detail);
    }
}
