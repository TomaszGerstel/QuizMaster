package com.tgerstel.quizmaster.shared;

import java.time.Duration;
import java.util.Optional;

/** A rate limit was exceeded (spec section 4, ticket 06). 429, with {@code Retry-After} when known. */
public class TooManyRequestsException extends RuntimeException {

    private final Duration retryAfter;

    public TooManyRequestsException(String message, Duration retryAfter) {
        super(message);
        this.retryAfter = retryAfter;
    }

    public Optional<Duration> retryAfter() {
        return Optional.ofNullable(retryAfter);
    }
}
