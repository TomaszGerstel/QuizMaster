package com.tgerstel.quizmaster.notification.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * How often and when a failed outbox event is tried again. The defaults keep the policy of the legacy event flow:
 * 5 attempts in total, waiting 30 s, 60 s, 5 min and 15 min between them.
 */
public final class RetryPolicy {

    private static final List<Duration> DEFAULT_BACKOFF = List.of(
            Duration.ofSeconds(30), Duration.ofSeconds(60), Duration.ofMinutes(5), Duration.ofMinutes(15));

    private final int maxAttempts;
    private final List<Duration> backoff;

    public RetryPolicy(int maxAttempts, List<Duration> backoff) {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("At least one attempt is required");
        }
        if (backoff == null || backoff.isEmpty()) {
            throw new IllegalArgumentException("Backoff must not be empty");
        }
        this.maxAttempts = maxAttempts;
        this.backoff = List.copyOf(backoff);
    }

    public static RetryPolicy defaults() {
        return new RetryPolicy(5, DEFAULT_BACKOFF);
    }

    /** Whether another attempt is allowed after {@code attemptsSoFar} attempts. */
    public boolean canRetry(int attemptsSoFar) {
        return attemptsSoFar < maxAttempts;
    }

    /** When the next attempt may start, after the {@code attemptsSoFar}-th attempt failed at {@code failedAt}. */
    public Instant nextAttemptAt(int attemptsSoFar, Instant failedAt) {
        int index = Math.min(Math.max(attemptsSoFar, 1), backoff.size()) - 1;
        return failedAt.plus(backoff.get(index));
    }

    public int maxAttempts() {
        return maxAttempts;
    }
}
