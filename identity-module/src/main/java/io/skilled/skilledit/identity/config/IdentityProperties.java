package io.skilled.skilledit.identity.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** {@code skilledit.security.*}: tokens, cookies, Google sign-in, CORS and the bootstrap admin. */
@Data
@Validated
@Configuration
@ConfigurationProperties(prefix = "skilledit.security")
public class IdentityProperties {

    @Valid
    @NotNull
    private Jwt jwt = new Jwt();

    @Valid
    @NotNull
    private Refresh refresh = new Refresh();

    @Valid
    @NotNull
    private Google google = new Google();

    @Valid
    @NotNull
    private Bootstrap bootstrap = new Bootstrap();

    @Valid
    @NotNull
    private Cors cors = new Cors();

    @Data
    public static class Jwt {
        /** The {@code iss} claim written and required on every access token. */
        @NotBlank
        private String issuer = "http://localhost:8081";

        @NotNull
        private Duration accessTokenTtl = Duration.ofMinutes(15);

        /** PKCS#8 PEM ({@code -----BEGIN PRIVATE KEY-----}). Literal {@code \n} sequences are accepted. */
        private String privateKeyPem = "";

        /** X.509 PEM ({@code -----BEGIN PUBLIC KEY-----}). */
        private String publicKeyPem = "";

        /**
         * When both PEMs are empty, sign with a key pair generated at startup. Tokens then stop working on
         * restart and are not shared between instances: for local development and tests only.
         */
        private boolean ephemeralKeysIfMissing = true;
    }

    @Data
    public static class Refresh {
        @NotNull
        private Duration ttl = Duration.ofDays(14);

        @NotBlank
        private String cookieName = "skilledit_rt";

        /** The cookie is only sent to the auth endpoints. */
        @NotBlank
        private String cookiePath = "/api/v1/auth";

        /** Must be true when served over HTTPS. */
        private boolean cookieSecure = false;

        @NotBlank
        private String sameSite = "Lax";
    }

    @Data
    public static class Google {
        /** OAuth client IDs whose ID tokens are accepted (the token's {@code aud}). Empty disables Google sign-in. */
        private List<String> clientIds = new ArrayList<>();
    }

    @Data
    public static class Bootstrap {
        /** This user becomes an admin on startup (if registered) and whenever they register or sign in with Google. */
        private String adminEmail = "";
    }

    @Data
    public static class Cors {
        private List<String> allowedOrigins = new ArrayList<>(List.of("http://localhost:5173"));
    }
}
