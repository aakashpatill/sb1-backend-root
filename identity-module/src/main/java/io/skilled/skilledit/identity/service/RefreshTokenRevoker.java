package io.skilled.skilledit.identity.service;

import io.skilled.skilledit.identity.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Revokes a whole token family in its own transaction. A separate bean so the {@code REQUIRES_NEW} proxy
 * applies: the caller then throws and rolls back, and the revocation must survive that.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class RefreshTokenRevoker {

    private final RefreshTokenRepository refreshTokenRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void revokeFamily(UUID familyId) {
        int revoked = refreshTokenRepository.revokeFamily(familyId, Instant.now());
        log.warn("Refresh token reuse detected: revoked {} active token(s) of family {}", revoked, familyId);
    }
}
