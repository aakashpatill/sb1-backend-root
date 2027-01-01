package io.skilled.skilledit.identity.service;

import io.skilled.skilledit.identity.domain.UserAccount;
import io.skilled.skilledit.identity.dto.AuthResponse;
import io.skilled.skilledit.identity.dto.GoogleSignInRequest;
import io.skilled.skilledit.identity.dto.LoginRequest;
import io.skilled.skilledit.identity.dto.RegisterRequest;
import io.skilled.skilledit.identity.dto.UserResponse;
import io.skilled.skilledit.identity.exception.AccountSuspendedException;
import io.skilled.skilledit.identity.exception.EmailAlreadyRegisteredException;
import io.skilled.skilledit.identity.exception.InvalidCredentialsException;
import io.skilled.skilledit.identity.exception.InvalidGoogleTokenException;
import io.skilled.skilledit.identity.exception.InvalidRefreshTokenException;
import io.skilled.skilledit.identity.exception.UserNotFoundException;
import io.skilled.skilledit.identity.repository.UserAccountRepository;
import io.skilled.skilledit.identity.domain.InstructorStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** Sign-up, sign-in (password and Google), refresh and sign-out. */
@Slf4j
@Service
public class AuthService {

    private static final int MAX_FULL_NAME = 150;

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final AccessTokenService accessTokenService;
    private final RefreshTokenService refreshTokenService;
    private final GoogleTokenVerifierService googleTokenVerifier;
    private final AdminBootstrap adminBootstrap;

    /**
     * Compared against when the email is unknown or has no password, so those answers take as long as a
     * wrong password and do not reveal which emails are registered.
     */
    private final String dummyHash;

    public AuthService(UserAccountRepository userAccountRepository, PasswordEncoder passwordEncoder,
                       AccessTokenService accessTokenService, RefreshTokenService refreshTokenService,
                       GoogleTokenVerifierService googleTokenVerifier, AdminBootstrap adminBootstrap) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.accessTokenService = accessTokenService;
        this.refreshTokenService = refreshTokenService;
        this.googleTokenVerifier = googleTokenVerifier;
        this.adminBootstrap = adminBootstrap;
        this.dummyHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    /** Creates a password account and signs it in. No email verification step yet. */
    @Transactional
    public AuthSession register(RegisterRequest request) {
        String email = UserAccount.normalizeEmail(request.email());
        if (userAccountRepository.existsByEmail(email)) {
            throw emailTaken();
        }
        UserAccount user = UserAccount.local(email, passwordEncoder.encode(request.password()), request.fullName().trim());
        if (request.registerAsInstructor()) {
            user.requestInstructor();
        }
        adminBootstrap.applyIfBootstrapAdmin(user);
        try {
            user = userAccountRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            // Two sign-ups with the same email at once: the unique index decides
            throw emailTaken();
        }
        log.info("Registered user {} (instructor status {})", user.getUserId(), user.getInstructorStatus());
        return startSession(user);
    }

    @Transactional
    public AuthSession login(LoginRequest request) {
        UserAccount user = userAccountRepository.findByEmail(UserAccount.normalizeEmail(request.email())).orElse(null);
        String hash = user == null ? null : user.getPasswordHash();
        // Always run BCrypt, also for unknown emails and Google-only accounts
        boolean matches = passwordEncoder.matches(request.password(), hash != null ? hash : dummyHash);
        if (hash == null || !matches) {
            throw new InvalidCredentialsException("Email or password is incorrect");
        }
        requireActive(user);
        return startSession(user);
    }

    /**
     * Signs in with Google, creating the account on first use. Matching order: the Google account ID, then
     * the verified email (linking it to an existing account), else a new account.
     */
    @Transactional
    public AuthSession googleSignIn(GoogleSignInRequest request) {
        GoogleIdentity google = googleTokenVerifier.verify(request.idToken());
        if (!google.emailVerified() || google.email() == null || google.subject() == null) {
            throw new InvalidGoogleTokenException("The Google account's email is not verified");
        }
        String email = UserAccount.normalizeEmail(google.email());

        UserAccount user = userAccountRepository.findByGoogleSub(google.subject())
                .orElseGet(() -> userAccountRepository.findByEmail(email)
                        .map(existing -> link(existing, google))
                        .orElseGet(() -> UserAccount.google(email, google.subject(), fullName(google, email),
                                google.pictureUrl())));
        requireActive(user);
        if (user.getAvatarUrl() == null && google.pictureUrl() != null) {
            user.setAvatarUrl(google.pictureUrl());
        }
        if (request.registerAsInstructor() && user.getInstructorStatus() == InstructorStatus.NONE) {
            user.requestInstructor();
        }
        adminBootstrap.applyIfBootstrapAdmin(user);
        try {
            user = userAccountRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw emailTaken();
        }
        return startSession(user);
    }

    /** Rotates the refresh token and issues an access token with the user's current roles. */
    @Transactional
    public AuthSession refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new InvalidRefreshTokenException("No refresh token");
        }
        IssuedRefreshToken next = refreshTokenService.rotate(rawRefreshToken);
        UserAccount user = userAccountRepository.findById(next.userId())
                .orElseThrow(() -> new InvalidRefreshTokenException("Refresh token is not valid"));
        requireActive(user);
        return new AuthSession(body(user), next);
    }

    /** Ends the session of this refresh token. Missing or unknown tokens are ignored. */
    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            refreshTokenService.revokeFamilyOf(rawRefreshToken);
        }
    }

    @Transactional(readOnly = true)
    public UserResponse me(UUID userId) {
        return userAccountRepository.findById(userId)
                .map(UserResponse::from)
                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + userId));
    }

    private UserAccount link(UserAccount existing, GoogleIdentity google) {
        if (existing.getGoogleSub() != null) {
            // The email already belongs to a different Google account
            throw emailTaken();
        }
        existing.linkGoogle(google.subject());
        log.info("Linked Google sign-in to user {}", existing.getUserId());
        return existing;
    }

    private AuthSession startSession(UserAccount user) {
        return new AuthSession(body(user), refreshTokenService.issueNewFamily(user.getUserId()));
    }

    private AuthResponse body(UserAccount user) {
        AccessTokenService.AccessToken token = accessTokenService.issue(user);
        return new AuthResponse(token.value(), AuthResponse.BEARER, token.expiresInSeconds(), UserResponse.from(user));
    }

    private static void requireActive(UserAccount user) {
        if (user.isSuspended()) {
            throw new AccountSuspendedException("This account is suspended");
        }
    }

    private static String fullName(GoogleIdentity google, String email) {
        String name = google.name() != null && !google.name().isBlank() ? google.name().trim() : email.substring(0, email.indexOf('@'));
        return name.length() > MAX_FULL_NAME ? name.substring(0, MAX_FULL_NAME) : name;
    }

    private static EmailAlreadyRegisteredException emailTaken() {
        return new EmailAlreadyRegisteredException("An account with this email already exists");
    }
}
