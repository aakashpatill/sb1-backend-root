package io.skilled.skilledit;

import io.skilled.skilledit.identity.domain.UserAccount;
import io.skilled.skilledit.identity.service.AccessTokenService;
import io.skilled.skilledit.identity.service.GoogleTokenVerifierService;
import io.skilled.skilledit.security.PlatformRole;
import io.skilled.skilledit.service.serviceimplementation.StorageServiceImpl;
import io.skilled.skilledit.service.serviceinterface.VideoStorageService;
import jakarta.servlet.http.Cookie;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * Shared setup of the MockMvc integration tests: one Spring context (and Postgres container) for all of
 * them, with storage and Google mocked so nothing leaves the machine.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = {
        "transcoder.pubsub.enabled=false",
        "skilledit.security.bootstrap.admin-email=" + IntegrationTestSupport.ADMIN_EMAIL
})
@AutoConfigureMockMvc
public abstract class IntegrationTestSupport {

    public static final String ADMIN_EMAIL = "admin@it.skilledit.test";
    protected static final String PASSWORD = "correct-horse-battery";
    protected static final String REFRESH_COOKIE = "skilledit_rt";

    @Autowired
    protected MockMvc mockMvc;
    @Autowired
    protected JsonMapper jsonMapper;
    @Autowired
    private AccessTokenService accessTokenService;

    @MockitoBean
    protected GoogleTokenVerifierService googleTokenVerifier;
    // The concrete type: CourseMapper injects StorageServiceImpl
    @MockitoBean
    protected StorageServiceImpl storageService;
    @MockitoBean
    protected VideoStorageService videoStorageService;

    /** A real access token for a user that need not exist in the database. */
    protected String bearer(UUID userId, PlatformRole... roles) {
        UserAccount user = UserAccount.local(userId + "@it.skilledit.test", "unused", "Test");
        user.setUserId(userId);
        List<PlatformRole> granted = Arrays.asList(roles);
        if (granted.contains(PlatformRole.ADMIN)) {
            user.grantAdmin();
        } else if (granted.contains(PlatformRole.INSTRUCTOR)) {
            user.approveInstructor(UUID.randomUUID());
        }
        return "Bearer " + accessTokenService.issue(user).value();
    }

    protected static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, String bearer) {
        return request.header(HttpHeaders.AUTHORIZATION, bearer);
    }

    protected static String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@it.skilledit.test";
    }

    /** Signs up (or, for the bootstrap admin on later calls, signs in) and returns the session. */
    protected Session register(String email, boolean asInstructor) throws Exception {
        MvcResult result = mockMvc.perform(json(post("/api/v1/auth/register"), Map.of(
                "email", email, "password", PASSWORD, "fullName", "Test User",
                "registerAsInstructor", asInstructor))).andReturn();
        if (result.getResponse().getStatus() == 409) {
            result = mockMvc.perform(json(post("/api/v1/auth/login"), Map.of("email", email, "password", PASSWORD)))
                    .andReturn();
        }
        return Session.from(result, jsonMapper);
    }

    protected Session admin() throws Exception {
        return register(ADMIN_EMAIL, false);
    }

    /** Uses the session's refresh cookie; the returned session has the rotated cookie and a fresh token. */
    protected Session refresh(Session session) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/refresh")
                .cookie(new Cookie(REFRESH_COOKIE, session.refreshToken()))).andReturn();
        return Session.from(result, jsonMapper);
    }

    /** Creates a category (admin only) and returns its ID. */
    protected UUID createCategory() throws Exception {
        MvcResult result = mockMvc.perform(auth(json(post("/api/v1/category"),
                        Map.of("categoryName", "Category " + UUID.randomUUID())), bearer(UUID.randomUUID(), PlatformRole.ADMIN)))
                .andReturn();
        assertStatus(result, 201);
        return UUID.fromString(body(result).path("categoryId").asString());
    }

    /** Creates a DRAFT course owned by the bearer's user and returns its ID. */
    protected UUID createCourse(String instructorBearer, UUID categoryId) throws Exception {
        MvcResult result = mockMvc.perform(auth(json(post("/api/v1/courses"),
                        Map.of("title", "Course " + UUID.randomUUID(), "categoryId", categoryId)), instructorBearer))
                .andReturn();
        assertStatus(result, 201);
        return UUID.fromString(body(result).path("courseId").asString());
    }

    /** Adds a section to the course and returns its ID. */
    protected UUID createSection(String instructorBearer, UUID courseId) throws Exception {
        MvcResult result = mockMvc.perform(auth(json(post("/api/v1/courses/" + courseId + "/sections"),
                        Map.of("title", "Section " + UUID.randomUUID())), instructorBearer))
                .andReturn();
        assertStatus(result, 201);
        return UUID.fromString(body(result).path("sectionId").asString());
    }

    private static void assertStatus(MvcResult result, int expected) throws Exception {
        int actual = result.getResponse().getStatus();
        if (actual != expected) {
            throw new AssertionError("Expected " + expected + " from " + result.getRequest().getRequestURI()
                    + " but got " + actual + ": " + result.getResponse().getContentAsString());
        }
    }

    protected MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Object body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(jsonMapper.writeValueAsString(body));
    }

    protected JsonNode body(MvcResult result) throws Exception {
        return jsonMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    protected record Session(int status, JsonNode body, String accessToken, String refreshToken) {

        static Session from(MvcResult result, JsonMapper jsonMapper) throws Exception {
            JsonNode body = jsonMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
            Cookie cookie = result.getResponse().getCookie(REFRESH_COOKIE);
            return new Session(result.getResponse().getStatus(), body,
                    body.path("accessToken").asString(null), cookie == null ? null : cookie.getValue());
        }

        public String bearer() {
            return "Bearer " + accessToken;
        }

        public UUID userId() {
            return UUID.fromString(body.path("user").path("userId").asString());
        }
    }
}
