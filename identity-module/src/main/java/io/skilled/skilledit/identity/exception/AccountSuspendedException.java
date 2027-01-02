package io.skilled.skilledit.identity.exception;

import org.springframework.http.HttpStatus;

/** The account exists but may not sign in (403). */
public class AccountSuspendedException extends IdentityException {
    public AccountSuspendedException(String detail) {
        super(HttpStatus.FORBIDDEN, "Account Suspended", detail);
    }
}
