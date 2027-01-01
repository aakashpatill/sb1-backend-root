package io.skilled.skilledit.identity.service;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import io.skilled.skilledit.identity.config.IdentityProperties;
import io.skilled.skilledit.identity.config.JwtSigningKeys;
import io.skilled.skilledit.identity.domain.UserAccount;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccessTokenServiceTest {

    private static final JwtSigningKeys KEYS = JwtSigningKeys.from(new IdentityProperties.Jwt());

    private final IdentityProperties properties = new IdentityProperties();
    private final NimbusJwtEncoder encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(KEYS.toJwk())));

    @Test
    void tokenCarriesIdentityAndRolesAndExpiresIn15Minutes() {
        UserAccount user = user();
        user.grantAdmin();
        AccessTokenService service = new AccessTokenService(encoder, KEYS, properties);

        AccessTokenService.AccessToken token = service.issue(user);
        Jwt jwt = decoder(properties.getJwt().getIssuer()).decode(token.value());

        assertThat(token.expiresInSeconds()).isEqualTo(900);
        assertThat(jwt.getSubject()).isEqualTo(user.getUserId().toString());
        assertThat(jwt.getClaimAsString("email")).isEqualTo("ada@example.com");
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("LEARNER", "INSTRUCTOR", "ADMIN");
        assertThat(jwt.getIssuer().toString()).isEqualTo("http://localhost:8081");
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(15));
        assertThat(jwt.getHeaders()).containsEntry("kid", KEYS.keyId()).containsEntry("alg", "RS256");
    }

    @Test
    void otherIssuerIsRejected() {
        String token = new AccessTokenService(encoder, KEYS, properties).issue(user()).value();

        assertThatThrownBy(() -> decoder("https://someone-else").decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void expiredTokenIsRejected() {
        Clock past = Clock.fixed(Instant.now().minus(Duration.ofHours(1)), ZoneOffset.UTC);
        String token = new AccessTokenService(encoder, KEYS, properties, past).issue(user()).value();

        assertThatThrownBy(() -> decoder(properties.getJwt().getIssuer()).decode(token)).isInstanceOf(JwtException.class);
    }

    private static NimbusJwtDecoder decoder(String issuer) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(KEYS.publicKey()).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));
        return decoder;
    }

    private static UserAccount user() {
        UserAccount user = UserAccount.local("ada@example.com", "hash", "Ada");
        user.setUserId(UUID.randomUUID());
        return user;
    }
}
