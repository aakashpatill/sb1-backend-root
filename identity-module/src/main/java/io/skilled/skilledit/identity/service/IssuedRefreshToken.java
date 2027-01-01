package io.skilled.skilledit.identity.service;

import java.time.Instant;
import java.util.UUID;

/** A new refresh token. {@code rawToken} goes only into the HttpOnly cookie; it is never stored. */
public record IssuedRefreshToken(String rawToken, UUID userId, Instant expiresAt) {
    @Override
    public String toString() {
        return "IssuedRefreshToken[rawToken=[REDACTED], userId=" + userId + ", expiresAt=" + expiresAt + "]";
    }
}
