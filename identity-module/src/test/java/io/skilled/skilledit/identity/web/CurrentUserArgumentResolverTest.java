package io.skilled.skilledit.identity.web;

import io.skilled.skilledit.security.AuthenticatedUser;
import io.skilled.skilledit.security.CurrentUser;
import io.skilled.skilledit.security.PlatformRole;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CurrentUserArgumentResolverTest {

    private final CurrentUserArgumentResolver resolver = new CurrentUserArgumentResolver();

    @SuppressWarnings("unused")
    void handler(@CurrentUser AuthenticatedUser required, @CurrentUser(required = false) AuthenticatedUser optional,
                 AuthenticatedUser unannotated) {
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void supportsOnlyAnnotatedAuthenticatedUser() throws Exception {
        assertThat(resolver.supportsParameter(param(0))).isTrue();
        assertThat(resolver.supportsParameter(param(1))).isTrue();
        assertThat(resolver.supportsParameter(param(2))).isFalse();
    }

    @Test
    void resolvesUserFromJwt() throws Exception {
        UUID id = UUID.randomUUID();
        authenticate(id.toString(), List.of("LEARNER", "INSTRUCTOR", "SOMETHING_NEW"));

        AuthenticatedUser user = (AuthenticatedUser) resolver.resolveArgument(param(0), null, null, null);

        assertThat(user.userId()).isEqualTo(id);
        assertThat(user.email()).isEqualTo("ada@example.com");
        assertThat(user.roles()).containsExactlyInAnyOrder(PlatformRole.LEARNER, PlatformRole.INSTRUCTOR);
    }

    @Test
    void anonymousIsNullWhenOptionalAndRejectedWhenRequired() throws Exception {
        assertThat(resolver.resolveArgument(param(1), null, null, null)).isNull();
        assertThatThrownBy(() -> resolver.resolveArgument(param(0), null, null, null))
                .isInstanceOf(AuthenticationCredentialsNotFoundException.class);
    }

    @Test
    void nonUuidSubjectIsTreatedAsAnonymous() throws Exception {
        authenticate("not-a-uuid", List.of("LEARNER"));

        assertThat(resolver.resolveArgument(param(1), null, null, null)).isNull();
    }

    private static void authenticate(String subject, List<String> roles) {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "RS256").subject(subject)
                .claim("email", "ada@example.com").claim("roles", roles).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
    }

    private static MethodParameter param(int index) throws NoSuchMethodException {
        Method method = CurrentUserArgumentResolverTest.class.getDeclaredMethod("handler",
                AuthenticatedUser.class, AuthenticatedUser.class, AuthenticatedUser.class);
        return new MethodParameter(method, index);
    }
}
