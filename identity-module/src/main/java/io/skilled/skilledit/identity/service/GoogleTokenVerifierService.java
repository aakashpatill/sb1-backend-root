package io.skilled.skilledit.identity.service;

import io.skilled.skilledit.identity.exception.InvalidGoogleTokenException;

/** Verifies Google ID tokens. An interface so tests can replace the network-backed implementation. */
public interface GoogleTokenVerifierService {

    /**
     * Checks the token's signature, issuer, audience (our client IDs) and expiry.
     *
     * @throws InvalidGoogleTokenException if the token is not valid, or Google sign-in is not configured
     */
    GoogleIdentity verify(String idToken);
}
