package com.tgerstel.quizmaster.notification.application;

import com.tgerstel.quizmaster.notification.domain.OutboxEvent;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Storage of outbox events.
 */
public interface OutboxRepository {

    /** Stores a new event; joins the caller's transaction. */
    void insert(OutboxEvent event);

    /**
     * Atomically takes the oldest PENDING event whose {@code nextAttemptAt <= now}: sets it PROCESSING, increments
     * its attempts and gives it a fresh claim id. Concurrent callers never receive the same event.
     */
    Optional<OutboxEvent> claimNext(Instant now);

    /**
     * Stores the outcome of a claimed event only if it is still PROCESSING under the same claim id.
     *
     * @return false when the claim was lost (recovered as stuck in the meantime)
     */
    boolean saveOutcome(OutboxEvent event);

    /** Returns PROCESSING events claimed before {@code claimedBefore} to PENDING; returns how many. */
    int releaseStuck(Instant claimedBefore);

    Optional<OutboxEvent> findById(UUID id);
}
