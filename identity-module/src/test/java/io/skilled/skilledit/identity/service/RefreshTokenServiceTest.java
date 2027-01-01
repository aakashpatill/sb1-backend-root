package io.skilled.skilledit.identity.service;

import io.skilled.skilledit.identity.config.IdentityProperties;
import io.skilled.skilledit.identity.domain.RefreshToken;
import io.skilled.skilledit.identity.exception.InvalidRefreshTokenException;
import io.skilled.skilledit.identity.repository.RefreshTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-01T12:00:00Z");
    private static final UUID USER = UUID.randomUUID();

    @Mock RefreshTokenRepository repository;
    @Mock RefreshTokenRevoker revoker;

    private RefreshTokenService service;

    @BeforeEach
    void setUp() {
        service = new RefreshTokenService(repository, revoker, new IdentityProperties(), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void newFamilyStoresOnlyTheHash() {
        IssuedRefreshToken issued = service.issueNewFamily(USER);

        ArgumentCaptor<RefreshToken> saved = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getTokenHash())
                .isEqualTo(RefreshTokenService.hash(issued.rawToken()))
                .isNotEqualTo(issued.rawToken())
                .hasSize(64);
        assertThat(saved.getValue().getUserId()).isEqualTo(USER);
        assertThat(issued.expiresAt()).isEqualTo(NOW.plus(Duration.ofDays(14)));
        // 32 random bytes, URL-safe Base64 without padding
        assertThat(issued.rawToken()).hasSize(43).doesNotContain("=", "+", "/");
    }

    @Test
    void rotationRevokesCurrentAndKeepsTheFamily() {
        RefreshToken current = token(NOW.plusSeconds(60));
        when(repository.findByTokenHash(current.getTokenHash())).thenReturn(Optional.of(current));

        IssuedRefreshToken next = service.rotate("raw");

        ArgumentCaptor<RefreshToken> saved = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getFamilyId()).isEqualTo(current.getFamilyId());
        assertThat(current.getRevokedAt()).isEqualTo(NOW);
        assertThat(current.getReplacedByHash()).isEqualTo(RefreshTokenService.hash(next.rawToken()));
        assertThat(next.userId()).isEqualTo(USER);
    }

    @Test
    void reusingARotatedTokenRevokesTheFamily() {
        RefreshToken current = token(NOW.plusSeconds(60));
        current.setRevokedAt(NOW.minusSeconds(5));
        when(repository.findByTokenHash(current.getTokenHash())).thenReturn(Optional.of(current));

        assertThatThrownBy(() -> service.rotate("raw")).isInstanceOf(InvalidRefreshTokenException.class);
        verify(revoker).revokeFamily(current.getFamilyId());
        verify(repository, never()).save(any());
    }

    @Test
    void expiredTokenIsRejectedWithoutRevokingTheFamily() {
        RefreshToken current = token(NOW);
        when(repository.findByTokenHash(current.getTokenHash())).thenReturn(Optional.of(current));

        assertThatThrownBy(() -> service.rotate("raw")).isInstanceOf(InvalidRefreshTokenException.class);
        verify(revoker, never()).revokeFamily(any());
        verify(repository, never()).save(any());
    }

    @Test
    void unknownTokenIsRejected() {
        when(repository.findByTokenHash(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.rotate("nope")).isInstanceOf(InvalidRefreshTokenException.class);
    }

    @Test
    void logoutRevokesTheFamily() {
        RefreshToken current = token(NOW.plusSeconds(60));
        when(repository.findByTokenHash(current.getTokenHash())).thenReturn(Optional.of(current));

        service.revokeFamilyOf("raw");

        verify(repository).revokeFamily(current.getFamilyId(), NOW);
    }

    private static RefreshToken token(Instant expiresAt) {
        return new RefreshToken(USER, RefreshTokenService.hash("raw"), UUID.randomUUID(), expiresAt);
    }
}
