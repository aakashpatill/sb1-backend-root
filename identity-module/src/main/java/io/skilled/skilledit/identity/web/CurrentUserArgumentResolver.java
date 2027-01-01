package io.skilled.skilledit.identity.web;

import io.skilled.skilledit.identity.service.AccessTokenService;
import io.skilled.skilledit.security.AuthenticatedUser;
import io.skilled.skilledit.security.CurrentUser;
import io.skilled.skilledit.security.PlatformRole;
import org.springframework.core.MethodParameter;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Resolves {@code @CurrentUser AuthenticatedUser} parameters from the verified access token, so business
 * modules see the caller without depending on Spring Security.
 */
public class CurrentUserArgumentResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(CurrentUser.class)
                && AuthenticatedUser.class.isAssignableFrom(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        AuthenticatedUser user = currentUser();
        CurrentUser annotation = parameter.getParameterAnnotation(CurrentUser.class);
        if (user == null && annotation != null && annotation.required()) {
            // Reaches the security entry point, which answers 401
            throw new AuthenticationCredentialsNotFoundException("Authentication is required to access this resource");
        }
        return user;
    }

    /** The caller, or null when the request carries no (valid) access token. */
    static AuthenticatedUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken token) || !token.isAuthenticated()) {
            return null;
        }
        Jwt jwt = token.getToken();
        UUID userId;
        try {
            userId = UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException | NullPointerException e) {
            return null;
        }
        return new AuthenticatedUser(userId, jwt.getClaimAsString(AccessTokenService.CLAIM_EMAIL), roles(jwt));
    }

    private static Set<PlatformRole> roles(Jwt jwt) {
        List<String> names = jwt.getClaimAsStringList(AccessTokenService.CLAIM_ROLES);
        Set<PlatformRole> roles = EnumSet.noneOf(PlatformRole.class);
        if (names != null) {
            for (String name : names) {
                try {
                    roles.add(PlatformRole.valueOf(name));
                } catch (IllegalArgumentException ignored) {
                    // A role this version does not know: skip it
                }
            }
        }
        return roles;
    }
}
