package io.skilled.skilledit.identity.exception;

import org.springframework.http.HttpStatus;

/** Missing, unknown, expired, revoked or reused refresh token (401). */
public class InvalidRefreshTokenException extends IdentityException {
    public InvalidRefreshTokenException(String detail) {
        super(HttpStatus.UNAUTHORIZED, "Invalid Refresh Token", detail);
    }
}
