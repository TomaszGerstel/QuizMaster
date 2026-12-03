package com.tgerstel.quizmaster.access.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * The configured secret that authenticates the Platform Admin (ADR-0004).
 *
 * <p>When no secret is configured, nothing matches, so platform endpoints stay closed. A configured secret must have
 * at least {@value #MIN_LENGTH} characters. Both sides are hashed before the constant-time comparison, so neither
 * the content nor the length of the secret leaks through timing.
 */
public final class PlatformSecret {

    public static final int MIN_LENGTH = 32;

    private final byte[] expectedDigest;

    public PlatformSecret(String configured) {
        if (configured == null || configured.isBlank()) {
            this.expectedDigest = null;
            return;
        }
        if (configured.length() < MIN_LENGTH) {
            throw new IllegalArgumentException(
                    "The platform secret must have at least " + MIN_LENGTH + " characters");
        }
        this.expectedDigest = digest(configured);
    }

    public boolean isConfigured() {
        return expectedDigest != null;
    }

    public boolean matches(String presented) {
        if (expectedDigest == null || presented == null || presented.isEmpty()) {
            return false;
        }
        return MessageDigest.isEqual(digest(presented), expectedDigest);
    }

    private static byte[] digest(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is required by every Java platform", e);
        }
    }
}
