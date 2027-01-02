package io.skilled.skilledit.security;

import io.skilled.skilledit.IntegrationTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.util.Map;
import java.util.UUID;

import static io.skilled.skilledit.security.PlatformRole.ADMIN;
import static io.skilled.skilledit.security.PlatformRole.INSTRUCTOR;
import static io.skilled.skilledit.security.PlatformRole.LEARNER;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** URL-level rules of the SecurityFilterChain, with real access tokens. */
class SecurityRulesTest extends IntegrationTestSupport {

    @Test
    void anonymousMutationIs401Problem() throws Exception {
        mockMvc.perform(json(post("/api/v1/category"), Map.of("categoryName", "X")))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Unauthorized"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.instance").value("/api/v1/category"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void garbageTokenIs401EvenOnPublicRoutes() throws Exception {
        mockMvc.perform(auth(get("/api/v1/category"), "Bearer not.a.jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("invalid_token")));
    }

    @Test
    void categoryMutationsNeedAdmin() throws Exception {
        mockMvc.perform(auth(json(post("/api/v1/category"), Map.of()), bearer(UUID.randomUUID(), LEARNER, INSTRUCTOR)))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Forbidden"));
        // Past security, the empty body fails validation
        mockMvc.perform(auth(json(post("/api/v1/category"), Map.of()), bearer(UUID.randomUUID(), ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void catalogReadsArePublic() throws Exception {
        mockMvc.perform(get("/api/v1/category")).andExpect(status().isOk());
        // Public route, the service answers: unknown course
        mockMvc.perform(get("/api/v1/courses/" + UUID.randomUUID())).andExpect(status().isNotFound());
    }

    @Test
    void docsArePublic() throws Exception {
        mockMvc.perform(get("/api-docs")).andExpect(status().isOk());
    }

    @Test
    void authoringNeedsInstructorRole() throws Exception {
        String learner = bearer(UUID.randomUUID(), LEARNER);
        mockMvc.perform(auth(get("/api/v1/courses/upload-url")
                        .param("fileName", "a.png").param("contentType", "image/png"), learner))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(json(post("/api/v1/courses"), Map.of()), learner))
                .andExpect(status().isForbidden());

        mockMvc.perform(auth(get("/api/v1/courses/upload-url")
                        .param("fileName", "a.png").param("contentType", "image/png"), bearer(UUID.randomUUID(), INSTRUCTOR)))
                .andExpect(status().isOk());
    }

    @Test
    void adminEndpointsNeedAdminRole() throws Exception {
        mockMvc.perform(auth(get("/api/v1/admin/instructors"), bearer(UUID.randomUUID(), INSTRUCTOR)))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(get("/api/v1/admin/instructors"), bearer(UUID.randomUUID(), ADMIN)))
                .andExpect(status().isOk());
    }

    @Test
    void corsPreflightFromTheWebAppIsAllowedWithCredentials() throws Exception {
        mockMvc.perform(options("/api/v1/courses")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization, Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true"));

        mockMvc.perform(options("/api/v1/courses")
                        .header(HttpHeaders.ORIGIN, "https://evil.example")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden());
    }
}
