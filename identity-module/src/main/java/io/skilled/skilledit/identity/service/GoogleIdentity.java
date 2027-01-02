package io.skilled.skilledit.identity.service;

/** The claims we use from a verified Google ID token. */
public record GoogleIdentity(String subject, String email, boolean emailVerified, String name, String pictureUrl) {
}
