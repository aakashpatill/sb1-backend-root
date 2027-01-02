package io.skilled.skilledit.identity.service;

import io.skilled.skilledit.identity.config.IdentityProperties;
import io.skilled.skilledit.identity.config.JwtSigningKeys;
import io.skilled.skilledit.identity.domain.UserAccount;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/** Mints the short-lived RS256 access tokens. */
@Service
public class AccessTokenService {

    public static final String CLAIM_EMAIL = "email";
    public static final String CLAIM_ROLES = "roles";

    private final JwtEncoder jwtEncoder;
    private final String keyId;
    private final String issuer;
    private final Duration ttl;
    private final Clock clock;

    @Autowired
    public AccessTokenService(JwtEncoder jwtEncoder, JwtSigningKeys keys, IdentityProperties properties) {
        this(jwtEncoder, keys, properties, Clock.systemUTC());
    }

    AccessTokenService(JwtEncoder jwtEncoder, JwtSigningKeys keys, IdentityProperties properties, Clock clock) {
        this.jwtEncoder = jwtEncoder;
        this.keyId = keys.keyId();
        this.issuer = properties.getJwt().getIssuer();
        this.ttl = properties.getJwt().getAccessTokenTtl();
        this.clock = clock;
    }

    public record AccessToken(String value, long expiresInSeconds) {
    }

    /** The token carries the user's roles as they are now; later changes show up at the next refresh. */
    public AccessToken issue(UserAccount user) {
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(user.getUserId().toString())
                .issuedAt(now)
                .expiresAt(now.plus(ttl))
                .claim(CLAIM_EMAIL, user.getEmail())
                .claim(CLAIM_ROLES, user.sortedRoles().stream().map(Enum::name).toList())
                .build();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).keyId(keyId).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new AccessToken(token, ttl.toSeconds());
    }
}
