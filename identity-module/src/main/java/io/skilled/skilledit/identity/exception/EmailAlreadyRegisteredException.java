package io.skilled.skilledit.identity.exception;

import org.springframework.http.HttpStatus;

/** An account already uses this email (409). */
public class EmailAlreadyRegisteredException extends IdentityException {
    public EmailAlreadyRegisteredException(String detail) {
        super(HttpStatus.CONFLICT, "Email Already Registered", detail);
    }
}
