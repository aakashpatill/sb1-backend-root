package io.skilled.skilledit.security;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuthenticatedUserTest {

    private static final UUID ID = UUID.randomUUID();

    @Test
    void learnerHasNoElevatedRoles() {
        AuthenticatedUser user = new AuthenticatedUser(ID, "a@b.io", Set.of(PlatformRole.LEARNER));

        assertThat(user.hasRole(PlatformRole.LEARNER)).isTrue();
        assertThat(user.isInstructor()).isFalse();
        assertThat(user.isAdmin()).isFalse();
    }

    @Test
    void adminIsAlsoInstructor() {
        AuthenticatedUser user = new AuthenticatedUser(ID, "a@b.io", EnumSet.allOf(PlatformRole.class));

        assertThat(user.isAdmin()).isTrue();
        assertThat(user.isInstructor()).isTrue();
    }

    @Test
    void rolesAreCopiedAndImmutable() {
        Set<PlatformRole> roles = EnumSet.of(PlatformRole.LEARNER);
        AuthenticatedUser user = new AuthenticatedUser(ID, "a@b.io", roles);

        roles.add(PlatformRole.ADMIN);

        assertThat(user.isAdmin()).isFalse();
        assertThatThrownBy(() -> user.roles().add(PlatformRole.ADMIN))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void rejectsMissingIdOrRoles() {
        assertThatThrownBy(() -> new AuthenticatedUser(null, "a@b.io", Set.of()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new AuthenticatedUser(ID, "a@b.io", null))
                .isInstanceOf(NullPointerException.class);
    }
}
