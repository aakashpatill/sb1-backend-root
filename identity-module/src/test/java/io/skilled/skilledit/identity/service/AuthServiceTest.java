package io.skilled.skilledit.identity.service;

import io.skilled.skilledit.identity.config.IdentityProperties;
import io.skilled.skilledit.identity.domain.AccountStatus;
import io.skilled.skilledit.identity.domain.InstructorStatus;
import io.skilled.skilledit.identity.domain.UserAccount;
import io.skilled.skilledit.identity.dto.GoogleSignInRequest;
import io.skilled.skilledit.identity.dto.LoginRequest;
import io.skilled.skilledit.identity.dto.RegisterRequest;
import io.skilled.skilledit.identity.exception.AccountSuspendedException;
import io.skilled.skilledit.identity.exception.EmailAlreadyRegisteredException;
import io.skilled.skilledit.identity.exception.InvalidCredentialsException;
import io.skilled.skilledit.identity.exception.InvalidGoogleTokenException;
import io.skilled.skilledit.identity.exception.InvalidRefreshTokenException;
import io.skilled.skilledit.identity.repository.UserAccountRepository;
import io.skilled.skilledit.security.PlatformRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {

    private static final String DUMMY = "dummy-hash";
    private static final String ADMIN_EMAIL = "boss@example.com";

    @Mock UserAccountRepository users;
    @Mock PasswordEncoder passwordEncoder;
    @Mock AccessTokenService accessTokens;
    @Mock RefreshTokenService refreshTokens;
    @Mock GoogleTokenVerifierService google;

    private AuthService service;

    @BeforeEach
    void setUp() {
        // The first encode() call is the dummy hash computed by the constructor
        when(passwordEncoder.encode(anyString())).thenReturn(DUMMY).thenAnswer(inv -> "hash:" + inv.getArgument(0));
        IdentityProperties properties = new IdentityProperties();
        properties.getBootstrap().setAdminEmail(" Boss@Example.com ");
        service = new AuthService(users, passwordEncoder, accessTokens, refreshTokens, google,
                new AdminBootstrap(users, properties));

        when(users.saveAndFlush(any(UserAccount.class))).thenAnswer(inv -> {
            UserAccount user = inv.getArgument(0);
            if (user.getUserId() == null) {
                user.setUserId(UUID.randomUUID());
            }
            return user;
        });
        when(accessTokens.issue(any())).thenReturn(new AccessTokenService.AccessToken("jwt", 900));
        when(refreshTokens.issueNewFamily(any()))
                .thenAnswer(inv -> new IssuedRefreshToken("rt", inv.getArgument(0), Instant.now()));
    }

    @Nested
    class Register {

        @Test
        void createsLearnerWithNormalizedEmailAndHashedPassword() {
            AuthSession session = service.register(new RegisterRequest("  Ada@Example.com ", "password1", " Ada ", false));

            UserAccount saved = savedUser();
            assertThat(saved.getEmail()).isEqualTo("ada@example.com");
            assertThat(saved.getPasswordHash()).isEqualTo("hash:password1");
            assertThat(saved.getFullName()).isEqualTo("Ada");
            assertThat(saved.isEmailVerified()).isFalse();
            assertThat(saved.sortedRoles()).containsExactly(PlatformRole.LEARNER);
            assertThat(saved.getInstructorStatus()).isEqualTo(InstructorStatus.NONE);
            assertThat(session.body().accessToken()).isEqualTo("jwt");
            assertThat(session.body().tokenType()).isEqualTo("Bearer");
            assertThat(session.refreshToken().userId()).isEqualTo(saved.getUserId());
        }

        @Test
        void instructorCheckboxMakesRequestPendingWithoutTheRole() {
            service.register(new RegisterRequest("ada@example.com", "password1", "Ada", true));

            UserAccount saved = savedUser();
            assertThat(saved.getInstructorStatus()).isEqualTo(InstructorStatus.PENDING);
            assertThat(saved.sortedRoles()).containsExactly(PlatformRole.LEARNER);
        }

        @Test
        void duplicateEmailIsConflict() {
            when(users.existsByEmail("ada@example.com")).thenReturn(true);

            assertThatThrownBy(() -> service.register(new RegisterRequest("ADA@example.com", "password1", "Ada", false)))
                    .isInstanceOf(EmailAlreadyRegisteredException.class);
            verify(users, never()).saveAndFlush(any());
        }

        @Test
        void bootstrapAdminGetsAllRoles() {
            service.register(new RegisterRequest(ADMIN_EMAIL, "password1", "Boss", false));

            UserAccount saved = savedUser();
            assertThat(saved.sortedRoles()).containsExactly(PlatformRole.LEARNER, PlatformRole.INSTRUCTOR, PlatformRole.ADMIN);
            assertThat(saved.getInstructorStatus()).isEqualTo(InstructorStatus.APPROVED);
        }
    }

    @Nested
    class Login {

        @Test
        void correctPasswordSignsIn() {
            UserAccount user = stored(UserAccount.local("ada@example.com", "hash:pw", "Ada"));
            when(passwordEncoder.matches("password1", "hash:pw")).thenReturn(true);

            AuthSession session = service.login(new LoginRequest(" ADA@example.com", "password1"));

            assertThat(session.body().user().userId()).isEqualTo(user.getUserId());
        }

        @Test
        void wrongPasswordIsUnauthorized() {
            stored(UserAccount.local("ada@example.com", "hash:pw", "Ada"));
            when(passwordEncoder.matches("wrong", "hash:pw")).thenReturn(false);

            assertThatThrownBy(() -> service.login(new LoginRequest("ada@example.com", "wrong")))
                    .isInstanceOf(InvalidCredentialsException.class);
        }

        @Test
        void unknownEmailStillRunsBcryptAgainstTheDummyHash() {
            when(users.findByEmail("nobody@example.com")).thenReturn(Optional.empty());
            when(passwordEncoder.matches("password1", DUMMY)).thenReturn(true);

            assertThatThrownBy(() -> service.login(new LoginRequest("nobody@example.com", "password1")))
                    .isInstanceOf(InvalidCredentialsException.class);
            verify(passwordEncoder).matches("password1", DUMMY);
        }

        @Test
        void googleOnlyAccountCannotUseAPassword() {
            stored(UserAccount.google("ada@example.com", "sub", "Ada", null));
            when(passwordEncoder.matches("password1", DUMMY)).thenReturn(true);

            assertThatThrownBy(() -> service.login(new LoginRequest("ada@example.com", "password1")))
                    .isInstanceOf(InvalidCredentialsException.class);
            verify(passwordEncoder).matches("password1", DUMMY);
        }

        @Test
        void suspendedAccountIsForbidden() {
            UserAccount user = stored(UserAccount.local("ada@example.com", "hash:pw", "Ada"));
            user.setStatus(AccountStatus.SUSPENDED);
            when(passwordEncoder.matches("password1", "hash:pw")).thenReturn(true);

            assertThatThrownBy(() -> service.login(new LoginRequest("ada@example.com", "password1")))
                    .isInstanceOf(AccountSuspendedException.class);
            verify(refreshTokens, never()).issueNewFamily(any());
        }
    }

    @Nested
    class GoogleSignIn {

        @Test
        void knownGoogleAccountSignsInAndCheckboxRequestsInstructor() {
            UserAccount user = withId(UserAccount.google("ada@example.com", "sub-1", "Ada", null));
            when(google.verify("token")).thenReturn(identity("sub-1", "ada@example.com", true));
            when(users.findByGoogleSub("sub-1")).thenReturn(Optional.of(user));

            service.googleSignIn(new GoogleSignInRequest("token", true));

            assertThat(user.getInstructorStatus()).isEqualTo(InstructorStatus.PENDING);
            verify(users, never()).findByEmail(any());
        }

        @Test
        void checkboxDoesNotResetAnApprovedInstructor() {
            UserAccount user = withId(UserAccount.google("ada@example.com", "sub-1", "Ada", null));
            user.approveInstructor(UUID.randomUUID());
            when(google.verify("token")).thenReturn(identity("sub-1", "ada@example.com", true));
            when(users.findByGoogleSub("sub-1")).thenReturn(Optional.of(user));

            service.googleSignIn(new GoogleSignInRequest("token", true));

            assertThat(user.getInstructorStatus()).isEqualTo(InstructorStatus.APPROVED);
        }

        @Test
        void unverifiedPasswordAccountWithSameEmailLosesItsPassword() {
            UserAccount squatter = withId(UserAccount.local("ada@example.com", "hash:pw", "Squatter"));
            when(google.verify("token")).thenReturn(identity("sub-1", "Ada@Example.com", true));
            when(users.findByGoogleSub("sub-1")).thenReturn(Optional.empty());
            when(users.findByEmail("ada@example.com")).thenReturn(Optional.of(squatter));

            service.googleSignIn(new GoogleSignInRequest("token", false));

            assertThat(squatter.getPasswordHash()).isNull();
            assertThat(squatter.getGoogleSub()).isEqualTo("sub-1");
            assertThat(squatter.isEmailVerified()).isTrue();
        }

        @Test
        void verifiedPasswordAccountIsLinkedAndKeepsItsPassword() {
            UserAccount user = withId(UserAccount.local("ada@example.com", "hash:pw", "Ada"));
            user.setEmailVerified(true);
            when(google.verify("token")).thenReturn(identity("sub-1", "ada@example.com", true));
            when(users.findByGoogleSub("sub-1")).thenReturn(Optional.empty());
            when(users.findByEmail("ada@example.com")).thenReturn(Optional.of(user));

            service.googleSignIn(new GoogleSignInRequest("token", false));

            assertThat(user.getPasswordHash()).isEqualTo("hash:pw");
            assertThat(user.getGoogleSub()).isEqualTo("sub-1");
        }

        @Test
        void emailOfAnotherGoogleAccountIsConflict() {
            UserAccount user = withId(UserAccount.google("ada@example.com", "sub-other", "Ada", null));
            when(google.verify("token")).thenReturn(identity("sub-1", "ada@example.com", true));
            when(users.findByGoogleSub("sub-1")).thenReturn(Optional.empty());
            when(users.findByEmail("ada@example.com")).thenReturn(Optional.of(user));

            assertThatThrownBy(() -> service.googleSignIn(new GoogleSignInRequest("token", false)))
                    .isInstanceOf(EmailAlreadyRegisteredException.class);
        }

        @Test
        void newGoogleUserIsCreatedVerifiedWithoutPassword() {
            when(google.verify("token")).thenReturn(
                    new GoogleIdentity("sub-1", "ada@example.com", true, "Ada Lovelace", "https://pic"));
            when(users.findByGoogleSub("sub-1")).thenReturn(Optional.empty());
            when(users.findByEmail("ada@example.com")).thenReturn(Optional.empty());

            service.googleSignIn(new GoogleSignInRequest("token", false));

            UserAccount saved = savedUser();
            assertThat(saved.getPasswordHash()).isNull();
            assertThat(saved.isEmailVerified()).isTrue();
            assertThat(saved.getFullName()).isEqualTo("Ada Lovelace");
            assertThat(saved.getAvatarUrl()).isEqualTo("https://pic");
            assertThat(saved.sortedRoles()).containsExactly(PlatformRole.LEARNER);
        }

        @Test
        void unverifiedGoogleEmailIsRejected() {
            when(google.verify("token")).thenReturn(identity("sub-1", "ada@example.com", false));

            assertThatThrownBy(() -> service.googleSignIn(new GoogleSignInRequest("token", false)))
                    .isInstanceOf(InvalidGoogleTokenException.class);
            verify(users, never()).saveAndFlush(any());
        }

        @Test
        void bootstrapAdminSigningInWithGoogleBecomesAdmin() {
            when(google.verify("token")).thenReturn(identity("sub-1", ADMIN_EMAIL, true));
            when(users.findByGoogleSub("sub-1")).thenReturn(Optional.empty());
            when(users.findByEmail(ADMIN_EMAIL)).thenReturn(Optional.empty());

            service.googleSignIn(new GoogleSignInRequest("token", false));

            assertThat(savedUser().isAdmin()).isTrue();
        }
    }

    @Nested
    class Refresh {

        @Test
        void rotatesAndReadsCurrentRolesFromTheDatabase() {
            UserAccount user = withId(UserAccount.local("ada@example.com", "hash:pw", "Ada"));
            user.approveInstructor(UUID.randomUUID());
            when(refreshTokens.rotate("rt")).thenReturn(new IssuedRefreshToken("rt2", user.getUserId(), Instant.now()));
            when(users.findById(user.getUserId())).thenReturn(Optional.of(user));

            AuthSession session = service.refresh("rt");

            assertThat(session.refreshToken().rawToken()).isEqualTo("rt2");
            assertThat(session.body().user().roles()).containsExactly(PlatformRole.LEARNER, PlatformRole.INSTRUCTOR);
            verify(accessTokens).issue(eq(user));
        }

        @Test
        void missingCookieIsUnauthorized() {
            assertThatThrownBy(() -> service.refresh(null)).isInstanceOf(InvalidRefreshTokenException.class);
            assertThatThrownBy(() -> service.refresh(" ")).isInstanceOf(InvalidRefreshTokenException.class);
        }
    }

    private UserAccount savedUser() {
        ArgumentCaptor<UserAccount> captor = ArgumentCaptor.forClass(UserAccount.class);
        verify(users).saveAndFlush(captor.capture());
        return captor.getValue();
    }

    private UserAccount stored(UserAccount user) {
        withId(user);
        when(users.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        return user;
    }

    private static UserAccount withId(UserAccount user) {
        user.setUserId(UUID.randomUUID());
        return user;
    }

    private static GoogleIdentity identity(String sub, String email, boolean verified) {
        return new GoogleIdentity(sub, email, verified, "Ada", null);
    }
}
