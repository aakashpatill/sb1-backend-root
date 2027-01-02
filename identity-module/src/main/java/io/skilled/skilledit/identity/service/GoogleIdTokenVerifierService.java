package io.skilled.skilledit.identity.service;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import io.skilled.skilledit.identity.config.IdentityProperties;
import io.skilled.skilledit.identity.exception.InvalidGoogleTokenException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.List;

/** {@link GoogleTokenVerifierService} backed by Google's verifier, which caches Google's public keys. */
@Slf4j
@Service
public class GoogleIdTokenVerifierService implements GoogleTokenVerifierService {

    private final List<String> clientIds;
    private final GoogleIdTokenVerifier verifier;

    public GoogleIdTokenVerifierService(IdentityProperties properties) {
        this.clientIds = properties.getGoogle().getClientIds().stream().filter(id -> !id.isBlank()).toList();
        this.verifier = new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), GsonFactory.getDefaultInstance())
                .setAudience(clientIds)
                .build();
        if (clientIds.isEmpty()) {
            log.info("skilledit.security.google.client-ids is empty: Google sign-in is disabled");
        }
    }

    @Override
    public GoogleIdentity verify(String idToken) {
        if (clientIds.isEmpty()) {
            throw new InvalidGoogleTokenException("Google sign-in is not configured");
        }
        GoogleIdToken token;
        try {
            token = verifier.verify(idToken);
        } catch (GeneralSecurityException | IOException | IllegalArgumentException e) {
            log.debug("Google ID token verification failed", e);
            throw new InvalidGoogleTokenException("Google ID token could not be verified");
        }
        if (token == null) {
            throw new InvalidGoogleTokenException("Google ID token is not valid");
        }
        GoogleIdToken.Payload payload = token.getPayload();
        return new GoogleIdentity(payload.getSubject(), payload.getEmail(),
                Boolean.TRUE.equals(payload.getEmailVerified()),
                (String) payload.get("name"), (String) payload.get("picture"));
    }
}
