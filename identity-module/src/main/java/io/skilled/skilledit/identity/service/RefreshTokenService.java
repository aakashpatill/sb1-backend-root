package io.skilled.skilledit.identity.service;

import io.skilled.skilledit.identity.config.IdentityProperties;
import io.skilled.skilledit.identity.domain.RefreshToken;
import io.skilled.skilledit.identity.exception.InvalidRefreshTokenException;
import io.skilled.skilledit.identity.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Opaque refresh tokens with rotation: every refresh replaces the token with a new one of the same family.
 * Presenting a token that was already rotated or revoked means it leaked, so the whole family is revoked.
 */
@Service
public class RefreshTokenService {

    private static final int TOKEN_BYTES = 32;

    private final RefreshTokenRepository refreshTokenRepository;
    private final RefreshTokenRevoker revoker;
    private final Duration ttl;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    @Autowired
    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository, RefreshTokenRevoker revoker,
                               IdentityProperties properties) {
        this(refreshTokenRepository, revoker, properties, Clock.systemUTC());
    }

    RefreshTokenService(RefreshTokenRepository refreshTokenRepository, RefreshTokenRevoker revoker,
                        IdentityProperties properties, Clock clock) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.revoker = revoker;
        this.ttl = properties.getRefresh().getTtl();
        this.clock = clock;
    }

    /** Starts a new session (sign-up or sign-in). */
    @Transactional
    public IssuedRefreshToken issueNewFamily(UUID userId) {
        return issue(userId, UUID.randomUUID());
    }

    /**
     * Replaces {@code rawToken} with a new token of the same family.
     *
     * @throws InvalidRefreshTokenException if the token is unknown, expired, or was already used (then the
     *                                      whole family is revoked, in its own transaction)
     */
    @Transactional
    public IssuedRefreshToken rotate(String rawToken) {
        RefreshToken current = refreshTokenRepository.findByTokenHash(hash(rawToken))
                .orElseThrow(() -> new InvalidRefreshTokenException("Refresh token is not valid"));
        if (current.isRevoked()) {
            revoker.revokeFamily(current.getFamilyId());
            throw new InvalidRefreshTokenException("Refresh token was already used; please sign in again");
        }
        Instant now = clock.instant();
        if (current.isExpired(now)) {
            throw new InvalidRefreshTokenException("Refresh token has expired; please sign in again");
        }
        IssuedRefreshToken next = issue(current.getUserId(), current.getFamilyId());
        current.setRevokedAt(now);
        current.setReplacedByHash(hash(next.rawToken()));
        return next;
    }

    /** Sign-out: ends the session the token belongs to. Unknown tokens are ignored. */
    @Transactional
    public void revokeFamilyOf(String rawToken) {
        refreshTokenRepository.findByTokenHash(hash(rawToken))
                .ifPresent(token -> refreshTokenRepository.revokeFamily(token.getFamilyId(), clock.instant()));
    }

    private IssuedRefreshToken issue(UUID userId, UUID familyId) {
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant expiresAt = clock.instant().plus(ttl);
        refreshTokenRepository.save(new RefreshToken(userId, hash(raw), familyId, expiresAt));
        return new IssuedRefreshToken(raw, userId, expiresAt);
    }

    /** SHA-256, lower-case hex. A fast hash is fine: the token has 256 bits of entropy. */
    static String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
