package com.tgerstel.quizmaster.notification.domain;

import java.time.Instant;
import java.util.UUID;

/**
 * An event waiting in the transactional outbox (ADR-0007). The payload is already serialised; the outbox does not
 * know event types, which belong to the publishing modules.
 *
 * <p>Claiming is atomic in the repository. The outcome of a claimed event ({@link #complete}, {@link #fail}) is
 * stored only if the event is still held by the same claim ({@code claimId}), so a worker whose claim was recovered
 * as stuck cannot overwrite the result of the next one.
 */
public record OutboxEvent(
        UUID id,
        String type,
        String payload,
        OutboxStatus status,
        int attempts,
        Instant createdAt,
        Instant nextAttemptAt,
        Instant claimedAt,
        String claimId,
        Instant processedAt,
        String lastError
) {

    private static final int MAX_ERROR_LENGTH = 2000;

    public OutboxEvent {
        if (id == null || type == null || type.isBlank() || payload == null || status == null || createdAt == null) {
            throw new IllegalArgumentException("Outbox event needs id, type, payload, status and createdAt");
        }
    }

    /** A new event, deliverable immediately. */
    public static OutboxEvent pending(UUID id, String type, String payload, Instant now) {
        return new OutboxEvent(id, type, payload, OutboxStatus.PENDING, 0, now, now, null, null, null, null);
    }

    public OutboxEvent complete(Instant now) {
        requireProcessing();
        return new OutboxEvent(id, type, payload, OutboxStatus.COMPLETED, attempts, createdAt, nextAttemptAt,
                claimedAt, claimId, now, null);
    }

    /** Back to PENDING with backoff, or FAILED when no attempts are left. */
    public OutboxEvent fail(String error, Instant now, RetryPolicy retryPolicy) {
        requireProcessing();
        var message = truncate(error);
        if (retryPolicy.canRetry(attempts)) {
            return new OutboxEvent(id, type, payload, OutboxStatus.PENDING, attempts, createdAt,
                    retryPolicy.nextAttemptAt(attempts, now), claimedAt, claimId, null, message);
        }
        return new OutboxEvent(id, type, payload, OutboxStatus.FAILED, attempts, createdAt, nextAttemptAt,
                claimedAt, claimId, now, message);
    }

    private void requireProcessing() {
        if (status != OutboxStatus.PROCESSING) {
            throw new IllegalStateException("Outbox event " + id + " is " + status + ", not PROCESSING");
        }
    }

    private static String truncate(String error) {
        if (error == null) {
            return "unknown error";
        }
        return error.length() <= MAX_ERROR_LENGTH ? error : error.substring(0, MAX_ERROR_LENGTH);
    }
}
