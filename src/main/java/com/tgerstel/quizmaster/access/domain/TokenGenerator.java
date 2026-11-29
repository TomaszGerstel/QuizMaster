package com.tgerstel.quizmaster.access.domain;

import java.security.SecureRandom;
import java.util.Base64;

/**
 * Creates the secrets behind Admin Links, Result Links and attempt tokens (ADR-0004):
 * 256 random bits from {@link SecureRandom}, encoded as URL-safe Base64 without padding (43 characters),
 * so a token can travel in a URL fragment or a header unchanged.
 */
public final class TokenGenerator {

    /** 32 bytes = 256 bits, well above the 128-bit minimum. */
    public static final int TOKEN_BYTES = 32;

    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();

    private final SecureRandom random;

    public TokenGenerator() {
        this(new SecureRandom());
    }

    public TokenGenerator(SecureRandom random) {
        if (random == null) {
            throw new IllegalArgumentException("SecureRandom is required");
        }
        this.random = random;
    }

    public String newToken() {
        var bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        return ENCODER.encodeToString(bytes);
    }
}
