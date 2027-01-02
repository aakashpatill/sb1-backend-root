package io.skilled.skilledit.identity;

import io.skilled.skilledit.IntegrationTestSupport;
import io.skilled.skilledit.identity.service.GoogleIdentity;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthFlowTest extends IntegrationTestSupport {

    @Test
    void registerSignsInWithHttpOnlyRefreshCookie() throws Exception {
        String email = uniqueEmail();

        mockMvc.perform(json(post("/api/v1/auth/register"), Map.of(
                        "email", "  " + email.toUpperCase() + " ", "password", PASSWORD, "fullName", "Ada")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(cookie().httpOnly(REFRESH_COOKIE, true))
                .andExpect(cookie().path(REFRESH_COOKIE, "/api/v1/auth"))
                .andExpect(cookie().sameSite(REFRESH_COOKIE, "Lax"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresInSeconds").value(900))
                .andExpect(jsonPath("$.user.email").value(email))
                .andExpect(jsonPath("$.user.roles[0]").value("LEARNER"))
                .andExpect(jsonPath("$.user.instructorStatus").value("NONE"))
                .andExpect(jsonPath("$.user.emailVerified").value(false))
                .andExpect(jsonPath("$.refreshToken").doesNotExist());
    }

    @Test
    void meNeedsTheAccessToken() throws Exception {
        Session session = register(uniqueEmail(), false);

        mockMvc.perform(auth(get("/api/v1/auth/me"), session.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(session.userId().toString()));
        mockMvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshRotatesAndReuseEndsTheSession() throws Exception {
        Session first = register(uniqueEmail(), false);

        Session second = refresh(first);
        assertThat(second.status()).isEqualTo(200);
        assertThat(second.refreshToken()).isNotBlank().isNotEqualTo(first.refreshToken());
        assertThat(second.accessToken()).isNotBlank();

        // Replaying the rotated cookie: rejected, and the whole family is revoked
        assertThat(refresh(first).status()).isEqualTo(401);
        assertThat(refresh(second).status()).isEqualTo(401);
    }

    @Test
    void logoutClearsCookieAndEndsTheSession() throws Exception {
        Session session = register(uniqueEmail(), false);

        mockMvc.perform(post("/api/v1/auth/logout").cookie(new Cookie(REFRESH_COOKIE, session.refreshToken())))
                .andExpect(status().isNoContent())
                .andExpect(cookie().maxAge(REFRESH_COOKIE, 0));

        assertThat(refresh(session).status()).isEqualTo(401);
    }

    @Test
    void refreshWithoutCookieIs401() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Invalid Refresh Token"));
    }

    @Test
    void duplicateEmailIs409() throws Exception {
        String email = uniqueEmail();
        register(email, false);

        mockMvc.perform(json(post("/api/v1/auth/register"), Map.of(
                        "email", email.toUpperCase(), "password", PASSWORD, "fullName", "Again")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Email Already Registered"));
    }

    @Test
    void loginChecksThePassword() throws Exception {
        String email = uniqueEmail();
        register(email, false);

        mockMvc.perform(json(post("/api/v1/auth/login"), Map.of("email", email, "password", "wrong-password")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Invalid Credentials"));
        mockMvc.perform(json(post("/api/v1/auth/login"), Map.of("email", "nobody-" + email, "password", PASSWORD)))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(json(post("/api/v1/auth/login"), Map.of("email", email.toUpperCase(), "password", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(cookie().exists(REFRESH_COOKIE));
    }

    @Test
    void invalidSignUpListsFieldErrors() throws Exception {
        mockMvc.perform(json(post("/api/v1/auth/register"), Map.of(
                        "email", "not-an-email", "password", "short", "fullName", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem("password")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("email")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("fullName")));
    }

    @Test
    void instructorCheckboxNeedsAdminApprovalThenRefresh() throws Exception {
        Session applicant = register(uniqueEmail(), true);
        assertThat(applicant.body().path("user").path("instructorStatus").asString()).isEqualTo("PENDING");
        mockMvc.perform(auth(json(post("/api/v1/courses"), Map.of()), applicant.bearer()))
                .andExpect(status().isForbidden());

        Session admin = admin();
        assertThat(admin.body().path("user").path("roles").toString()).contains("ADMIN", "INSTRUCTOR", "LEARNER");
        mockMvc.perform(auth(get("/api/v1/admin/instructors").param("status", "PENDING"), admin.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].userId", hasItem(applicant.userId().toString())));
        mockMvc.perform(auth(post("/api/v1/admin/instructors/" + applicant.userId() + "/approve"), admin.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.instructorStatus").value("APPROVED"));

        // The old access token still says LEARNER; a refresh picks up the new role
        Session refreshed = refresh(applicant);
        assertThat(refreshed.body().path("user").path("roles").toString()).contains("INSTRUCTOR");
        mockMvc.perform(auth(json(post("/api/v1/courses"), Map.of()), refreshed.bearer()))
                .andExpect(status().isBadRequest()); // past security: the empty body is invalid
    }

    @Test
    void rejectAndAskAgain() throws Exception {
        Session applicant = register(uniqueEmail(), true);
        Session admin = admin();

        mockMvc.perform(auth(json(post("/api/v1/admin/instructors/" + applicant.userId() + "/reject"),
                        Map.of("reason", "Add a bio")), admin.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.instructorStatus").value("REJECTED"));
        mockMvc.perform(auth(post("/api/v1/users/me/request-instructor"), applicant.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.instructorStatus").value("PENDING"));
        mockMvc.perform(auth(post("/api/v1/users/me/request-instructor"), applicant.bearer()))
                .andExpect(status().isConflict());
    }

    @Test
    void adminCanMakeAnotherAdmin() throws Exception {
        Session user = register(uniqueEmail(), false);

        mockMvc.perform(auth(post("/api/v1/admin/users/" + user.userId() + "/make-admin"), admin().bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles.length()").value(3))
                .andExpect(jsonPath("$.instructorStatus").value("APPROVED"));
    }

    @Test
    void googleSignInCreatesVerifiedAccount() throws Exception {
        String email = uniqueEmail();
        String sub = UUID.randomUUID().toString();
        when(googleTokenVerifier.verify("google-token"))
                .thenReturn(new GoogleIdentity(sub, email, true, "Grace Hopper", "https://pic.example/g.png"));

        MvcResult first = mockMvc.perform(json(post("/api/v1/auth/google"),
                        Map.of("idToken", "google-token", "registerAsInstructor", true)))
                .andExpect(status().isOk())
                .andExpect(cookie().httpOnly(REFRESH_COOKIE, true))
                .andExpect(jsonPath("$.user.email").value(email))
                .andExpect(jsonPath("$.user.emailVerified").value(true))
                .andExpect(jsonPath("$.user.instructorStatus").value("PENDING"))
                .andReturn();

        // Second sign-in finds the same account by Google ID
        mockMvc.perform(json(post("/api/v1/auth/google"), Map.of("idToken", "google-token")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.userId").value(body(first).path("user").path("userId").asString()));

        // No password on a Google-only account
        mockMvc.perform(json(post("/api/v1/auth/login"), Map.of("email", email, "password", PASSWORD)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void googleTakesOverAnUnverifiedPasswordSignUp() throws Exception {
        String email = uniqueEmail();
        register(email, false); // an email "squatter"
        when(googleTokenVerifier.verify("owner-token"))
                .thenReturn(new GoogleIdentity(UUID.randomUUID().toString(), email, true, "Owner", null));

        mockMvc.perform(json(post("/api/v1/auth/google"), Map.of("idToken", "owner-token")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.emailVerified").value(true));

        mockMvc.perform(json(post("/api/v1/auth/login"), Map.of("email", email, "password", PASSWORD)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void suspendedUserCannotSignInOrRefreshUntilReactivated() throws Exception {
        String email = uniqueEmail();
        Session user = register(email, false);
        Session admin = admin();

        mockMvc.perform(auth(post("/api/v1/admin/users/" + user.userId() + "/suspend"), user.bearer()))
                .andExpect(status().isForbidden());
        mockMvc.perform(auth(post("/api/v1/admin/users/" + user.userId() + "/suspend"), admin.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENDED"));
        mockMvc.perform(auth(post("/api/v1/admin/users/" + user.userId() + "/suspend"), admin.bearer()))
                .andExpect(status().isConflict());

        mockMvc.perform(json(post("/api/v1/auth/login"), java.util.Map.of("email", email, "password", PASSWORD)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Account Suspended"));
        // Every session was ended
        assertThat(refresh(user).status()).isEqualTo(401);

        mockMvc.perform(auth(post("/api/v1/admin/users/" + user.userId() + "/reactivate"), admin.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        mockMvc.perform(json(post("/api/v1/auth/login"), java.util.Map.of("email", email, "password", PASSWORD)))
                .andExpect(status().isOk());
    }

    @Test
    void adminsAndYourselfCannotBeSuspended() throws Exception {
        Session admin = admin();
        mockMvc.perform(auth(post("/api/v1/admin/users/" + admin.userId() + "/suspend"), admin.bearer()))
                .andExpect(status().isConflict());
        Session other = register(uniqueEmail(), false);
        mockMvc.perform(auth(post("/api/v1/admin/users/" + other.userId() + "/make-admin"), admin.bearer()))
                .andExpect(status().isOk());
        mockMvc.perform(auth(post("/api/v1/admin/users/" + other.userId() + "/suspend"), admin.bearer()))
                .andExpect(status().isConflict());
        mockMvc.perform(auth(post("/api/v1/admin/users/" + UUID.randomUUID() + "/suspend"), admin.bearer()))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminSearchesAndLooksUpUsers() throws Exception {
        String email = uniqueEmail();
        Session user = register(email, true);
        Session admin = admin();

        mockMvc.perform(auth(get("/api/v1/admin/users").param("q", email.substring(0, 20).toUpperCase()), admin.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].email").value(email))
                .andExpect(jsonPath("$.content[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.content[0].instructorStatus").value("PENDING"));
        mockMvc.perform(auth(get("/api/v1/admin/users").param("role", "ADMIN").param("size", "100"), admin.bearer()))
                .andExpect(jsonPath("$.content[*].email", hasItem(ADMIN_EMAIL)));
        mockMvc.perform(auth(get("/api/v1/admin/users").param("q", "%"), admin.bearer()))
                .andExpect(status().isOk());

        mockMvc.perform(auth(get("/api/v1/admin/users/lookup")
                        .param("ids", user.userId() + "," + UUID.randomUUID()), admin.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].fullName").value("Test User"));
        mockMvc.perform(auth(get("/api/v1/admin/users"), user.bearer()))
                .andExpect(status().isForbidden());
    }
}
