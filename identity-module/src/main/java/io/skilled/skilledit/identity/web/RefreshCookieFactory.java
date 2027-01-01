package io.skilled.skilledit.identity.web;

import io.skilled.skilledit.identity.config.IdentityProperties;
import io.skilled.skilledit.identity.service.IssuedRefreshToken;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/** Builds the HttpOnly refresh-token cookie, scoped to the auth endpoints. */
@Component
public class RefreshCookieFactory {

    private final IdentityProperties.Refresh config;

    public RefreshCookieFactory(IdentityProperties properties) {
        this.config = properties.getRefresh();
    }

    public ResponseCookie create(IssuedRefreshToken token) {
        Duration maxAge = Duration.between(Instant.now(), token.expiresAt());
        return base(token.rawToken()).maxAge(maxAge.isNegative() ? Duration.ZERO : maxAge).build();
    }

    /** Tells the browser to drop the cookie. */
    public ResponseCookie clear() {
        return base("").maxAge(Duration.ZERO).build();
    }

    private ResponseCookie.ResponseCookieBuilder base(String value) {
        return ResponseCookie.from(config.getCookieName(), value)
                .httpOnly(true)
                .secure(config.isCookieSecure())
                .sameSite(config.getSameSite())
                .path(config.getCookiePath());
    }
}
