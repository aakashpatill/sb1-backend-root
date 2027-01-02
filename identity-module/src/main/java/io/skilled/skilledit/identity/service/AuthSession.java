package io.skilled.skilledit.identity.service;

import io.skilled.skilledit.identity.dto.AuthResponse;

/** What a successful sign-in returns: the JSON body and the refresh token for the cookie. */
public record AuthSession(AuthResponse body, IssuedRefreshToken refreshToken) {
}
