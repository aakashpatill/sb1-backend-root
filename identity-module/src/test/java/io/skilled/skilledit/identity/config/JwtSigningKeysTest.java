package io.skilled.skilledit.identity.config;

import org.junit.jupiter.api.Test;

import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtSigningKeysTest {

    @Test
    void generatesEphemeralKeyWhenNoneConfigured() {
        JwtSigningKeys keys = JwtSigningKeys.from(new IdentityProperties.Jwt());

        assertThat(keys.publicKey().getModulus().bitLength()).isEqualTo(JwtSigningKeys.EPHEMERAL_KEY_SIZE);
        assertThat(keys.keyId()).isNotBlank();
    }

    @Test
    void failsWithoutKeysWhenEphemeralFallbackIsOff() {
        IdentityProperties.Jwt jwt = new IdentityProperties.Jwt();
        jwt.setEphemeralKeysIfMissing(false);

        assertThatThrownBy(() -> JwtSigningKeys.from(jwt)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void failsWhenOnlyOneKeyIsConfigured() {
        IdentityProperties.Jwt jwt = new IdentityProperties.Jwt();
        jwt.setPublicKeyPem("-----BEGIN PUBLIC KEY-----\nAAAA\n-----END PUBLIC KEY-----");

        assertThatThrownBy(() -> JwtSigningKeys.from(jwt)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void readsPemKeysIncludingEscapedNewlinesWithStableKeyId() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        var pair = generator.generateKeyPair();
        IdentityProperties.Jwt jwt = new IdentityProperties.Jwt();
        jwt.setEphemeralKeysIfMissing(false);
        // As it would arrive in a one-line environment variable
        jwt.setPrivateKeyPem(pem("PRIVATE KEY", pair.getPrivate().getEncoded()).replace("\n", "\\n"));
        jwt.setPublicKeyPem(pem("PUBLIC KEY", pair.getPublic().getEncoded()));

        JwtSigningKeys first = JwtSigningKeys.from(jwt);
        JwtSigningKeys second = JwtSigningKeys.from(jwt);

        assertThat(first.publicKey()).isEqualTo((RSAPublicKey) pair.getPublic());
        assertThat(first.privateKey().getModulus()).isEqualTo(((RSAPrivateKey) pair.getPrivate()).getModulus());
        assertThat(first.keyId()).isEqualTo(second.keyId());
    }

    private static String pem(String type, byte[] der) {
        return "-----BEGIN " + type + "-----\n" + Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(der)
                + "\n-----END " + type + "-----\n";
    }
}
