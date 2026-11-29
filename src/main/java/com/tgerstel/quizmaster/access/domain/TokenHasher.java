package com.tgerstel.quizmaster.access.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Turns a token into the value that is stored, and checks a presented token against it (ADR-0004: only hashes are
 * stored, so a database leak grants no access).
 *
 * <p>Plain SHA-256 without salt or stretching is sufficient here because tokens are 256-bit random values from
 * {@link TokenGenerator}, not user-chosen passwords; it also keeps the hash usable as a unique lookup key.
 */
public final class TokenHasher {

    private static final String ALGORITHM = "SHA-256";
    private static final HexFormat HEX = HexFormat.of();

    /** Lowercase hex SHA-256 of the token (64 characters). */
    public String hash(String token) {
        if (token == null || token.isEmpty()) {
            throw new IllegalArgumentException("Token must not be empty");
        }
        return HEX.formatHex(digest(token));
    }

    /**
     * Whether {@code token} hashes to {@code storedHash}. The digests are compared in constant time
     * ({@link MessageDigest#isEqual}), so the comparison does not leak how many leading characters match.
     * Missing or malformed input never matches.
     */
    public boolean matches(String token, String storedHash) {
        if (token == null || token.isEmpty() || storedHash == null) {
            return false;
        }
        byte[] expected;
        try {
            expected = HEX.parseHex(storedHash);
        } catch (IllegalArgumentException malformed) {
            return false;
        }
        return MessageDigest.isEqual(digest(token), expected);
    }

    private static byte[] digest(String token) {
        try {
            return MessageDigest.getInstance(ALGORITHM).digest(token.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is required by every Java platform", e);
        }
    }
}
