package io.skilled.skilledit.identity.config;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.RSAKey;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.converter.RsaKeyConverters;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;

/**
 * The RSA key pair that signs and verifies access tokens, with its key ID (the JWK thumbprint, so the same
 * key always gets the same {@code kid}).
 */
@Slf4j
public record JwtSigningKeys(RSAPublicKey publicKey, RSAPrivateKey privateKey, String keyId) {

    static final int EPHEMERAL_KEY_SIZE = 2048;

    public static JwtSigningKeys from(IdentityProperties.Jwt jwt) {
        boolean hasPrivate = hasText(jwt.getPrivateKeyPem());
        boolean hasPublic = hasText(jwt.getPublicKeyPem());
        if (hasPrivate != hasPublic) {
            throw new IllegalStateException("Set both skilledit.security.jwt.private-key-pem and public-key-pem, or neither");
        }
        if (hasPrivate) {
            RSAPrivateKey privateKey = RsaKeyConverters.pkcs8().convert(pem(jwt.getPrivateKeyPem()));
            RSAPublicKey publicKey = RsaKeyConverters.x509().convert(pem(jwt.getPublicKeyPem()));
            return withThumbprint(publicKey, privateKey);
        }
        if (!jwt.isEphemeralKeysIfMissing()) {
            throw new IllegalStateException("No JWT signing key configured: set JWT_PRIVATE_KEY_PEM and JWT_PUBLIC_KEY_PEM, "
                    + "or allow skilledit.security.jwt.ephemeral-keys-if-missing for local development");
        }
        log.warn("No JWT signing key configured: using a key pair generated at startup. Access tokens will not "
                + "survive a restart or work across instances. Do not use this in production.");
        KeyPair pair = generate();
        return withThumbprint((RSAPublicKey) pair.getPublic(), (RSAPrivateKey) pair.getPrivate());
    }

    public RSAKey toJwk() {
        return new RSAKey.Builder(publicKey).privateKey(privateKey).keyID(keyId).build();
    }

    private static JwtSigningKeys withThumbprint(RSAPublicKey publicKey, RSAPrivateKey privateKey) {
        try {
            String kid = new RSAKey.Builder(publicKey).build().computeThumbprint().toString();
            return new JwtSigningKeys(publicKey, privateKey, kid);
        } catch (JOSEException e) {
            throw new IllegalStateException("Could not compute the JWT key ID", e);
        }
    }

    private static KeyPair generate() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(EPHEMERAL_KEY_SIZE);
            return generator.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("RSA is not available", e);
        }
    }

    /** Environment variables often carry PEMs on one line with literal "\n". */
    private static ByteArrayInputStream pem(String value) {
        return new ByteArrayInputStream(value.replace("\\n", "\n").trim().getBytes(StandardCharsets.US_ASCII));
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
