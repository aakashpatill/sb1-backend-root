package io.skilled.skilledit.identity.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class ProblemDetailSecurityHandlersTest {

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final ProblemDetailSecurityHandlers handlers = new ProblemDetailSecurityHandlers(jsonMapper);

    @Test
    void missingTokenIs401Problem() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        handlers.commence(request(), response, new InsufficientAuthenticationException("no token"));

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentType()).startsWith("application/problem+json");
        assertThat(response.getHeader("WWW-Authenticate")).isEqualTo("Bearer");
        JsonNode body = jsonMapper.readTree(response.getContentAsString());
        assertThat(body.path("type").asString()).isEqualTo("about:blank");
        assertThat(body.path("title").asString()).isEqualTo("Unauthorized");
        assertThat(body.path("status").asInt()).isEqualTo(401);
        assertThat(body.path("detail").asString()).isNotBlank();
        assertThat(body.path("instance").asString()).isEqualTo("/api/v1/courses");
        assertThat(body.path("timestamp").asString()).isNotBlank();
    }

    @Test
    void invalidTokenSaysSoInWwwAuthenticate() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        handlers.commence(request(), response, new OAuth2AuthenticationException(new OAuth2Error("invalid_token")));

        assertThat(response.getHeader("WWW-Authenticate")).isEqualTo("Bearer error=\"invalid_token\"");
        assertThat(jsonMapper.readTree(response.getContentAsString()).path("detail").asString()).contains("expired");
    }

    @Test
    void accessDeniedIs403Problem() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        handlers.handle(request(), response, new AccessDeniedException("nope"));

        assertThat(response.getStatus()).isEqualTo(403);
        JsonNode body = jsonMapper.readTree(response.getContentAsString());
        assertThat(body.path("title").asString()).isEqualTo("Forbidden");
        assertThat(body.path("status").asInt()).isEqualTo(403);
    }

    private static MockHttpServletRequest request() {
        return new MockHttpServletRequest("POST", "/api/v1/courses");
    }
}
