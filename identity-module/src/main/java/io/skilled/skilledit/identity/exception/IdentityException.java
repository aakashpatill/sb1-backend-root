package io.skilled.skilledit.identity.exception;

import org.springframework.http.HttpStatus;

/** Base of identity errors. Each one carries the HTTP status and Problem Details title it is answered with. */
public abstract class IdentityException extends RuntimeException {

    private final HttpStatus status;
    private final String title;

    protected IdentityException(HttpStatus status, String title, String detail) {
        super(detail);
        this.status = status;
        this.title = title;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getTitle() {
        return title;
    }
}
