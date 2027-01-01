package io.skilled.skilledit.security;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * The caller of a request, as read from a verified access token. Free of Spring Security types so that
 * business modules (catalog, enrollment) can take it as a parameter without depending on the security stack.
 *
 * @param userId the user's ID (the token's {@code sub})
 * @param email  the user's normalized email
 * @param roles  the roles in the token; may be stale by up to one access-token lifetime
 */
public record AuthenticatedUser(UUID userId, String email, Set<PlatformRole> roles) {

    public AuthenticatedUser {
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(roles, "roles");
        roles = Set.copyOf(roles);
    }

    public boolean hasRole(PlatformRole role) {
        return roles.contains(role);
    }

    public boolean isInstructor() {
        return hasRole(PlatformRole.INSTRUCTOR);
    }

    public boolean isAdmin() {
        return hasRole(PlatformRole.ADMIN);
    }
}
