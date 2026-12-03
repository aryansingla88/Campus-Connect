package com.campus.Campus_Connect.features.security;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.campus.Campus_Connect.common.exception.ServiceUnavailableException;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.Collections;
import java.util.Locale;

/** Verifies the Google ID token presented during account registration. */
@Service
public class GoogleIdTokenVerifierService {

    private static final String INSTITUTIONAL_DOMAIN = "nitkkr.ac.in";

    @Value("${google.oauth.client-id:}")
    private String clientId;

    public VerifiedGoogleIdentity verifyInstitutionalIdentity(String rawIdToken) {
        if (rawIdToken == null || rawIdToken.isBlank()) {
            throw new IllegalArgumentException("Google verification is required.");
        }
        if (clientId == null || clientId.isBlank()) {
            throw new ServiceUnavailableException("Google verification is temporarily unavailable. Please try again later.");
        }

        try {
            GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(
                    new NetHttpTransport(), GsonFactory.getDefaultInstance())
                    .setAudience(Collections.singletonList(clientId))
                    .build();

            GoogleIdToken idToken = verifier.verify(rawIdToken);
            if (idToken == null) {
                throw new IllegalArgumentException("Google ID token is invalid or expired.");
            }

            GoogleIdToken.Payload payload = idToken.getPayload();
            String email = payload.getEmail();
            if (email == null || email.isBlank() || !Boolean.TRUE.equals(payload.getEmailVerified())) {
                throw new IllegalArgumentException("Google account email is not verified.");
            }

            String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
            String suffix = "@" + INSTITUTIONAL_DOMAIN;
            if (!normalizedEmail.endsWith(suffix)) {
                throw new IllegalArgumentException("Only @nitkkr.ac.in Google accounts can register.");
            }

            String localPart = normalizedEmail.substring(0, normalizedEmail.length() - suffix.length());
            if (localPart.isBlank() || localPart.contains("@")) {
                throw new IllegalArgumentException("Invalid institutional email address.");
            }

            return new VerifiedGoogleIdentity(normalizedEmail, localPart);
        } catch (GeneralSecurityException | IOException exception) {
            throw new IllegalArgumentException("Google ID token could not be verified. Please try again.");
        }
    }

    public record VerifiedGoogleIdentity(String email, String emailLocalPart) {
        public boolean isStudent() {
            return emailLocalPart.matches("[0-9]+");
        }
    }
}
