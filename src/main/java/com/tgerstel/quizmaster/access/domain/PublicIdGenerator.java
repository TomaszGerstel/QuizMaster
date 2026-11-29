package com.tgerstel.quizmaster.access.domain;

import java.security.SecureRandom;

/**
 * Creates the identifier used in Public Links (ADR-0004): random base62 instead of a Mongo {@code ObjectId},
 * which is partly predictable (timestamp and counter). With the default 12 characters there are 62^12 ≈ 3.2·10^21
 * possible ids, so a Quiz or Survey shared only by link cannot be found by guessing.
 *
 * <p>Ids are not checked for uniqueness here. Callers rely on a unique index and retry with a new id on the
 * (practically impossible) collision.
 */
public final class PublicIdGenerator {

    public static final int MIN_LENGTH = 10;
    public static final int DEFAULT_LENGTH = 12;
    static final String ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";

    private final SecureRandom random;
    private final int length;

    public PublicIdGenerator() {
        this(new SecureRandom(), DEFAULT_LENGTH);
    }

    public PublicIdGenerator(SecureRandom random, int length) {
        if (random == null) {
            throw new IllegalArgumentException("SecureRandom is required");
        }
        if (length < MIN_LENGTH) {
            throw new IllegalArgumentException("Public id length must be at least " + MIN_LENGTH);
        }
        this.random = random;
        this.length = length;
    }

    public String newPublicId() {
        var id = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            // nextInt(bound) is unbiased, unlike taking a random byte modulo 62
            id.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return id.toString();
    }
}
