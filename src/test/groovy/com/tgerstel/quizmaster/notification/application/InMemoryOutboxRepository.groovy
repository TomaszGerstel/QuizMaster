package com.tgerstel.quizmaster.notification.application

import com.tgerstel.quizmaster.notification.domain.OutboxEvent
import com.tgerstel.quizmaster.notification.domain.OutboxStatus

import java.time.Instant

/**
 * Single-threaded fake of the outbox storage, mirroring the claim-id rules of the Mongo adapter.
 */
class InMemoryOutboxRepository implements OutboxRepository {

    final Map<UUID, OutboxEvent> events = new LinkedHashMap<>()

    @Override
    void insert(OutboxEvent event) {
        events[event.id()] = event
    }

    @Override
    Optional<OutboxEvent> claimNext(Instant now) {
        def due = events.values()
                .findAll { it.status() == OutboxStatus.PENDING && !it.nextAttemptAt().isAfter(now) }
                .min { a, b -> a.nextAttemptAt() <=> b.nextAttemptAt() ?: a.createdAt() <=> b.createdAt() }
        if (due == null) {
            return Optional.empty()
        }
        def claimed = new OutboxEvent(due.id(), due.type(), due.payload(), OutboxStatus.PROCESSING, due.attempts() + 1,
                due.createdAt(), due.nextAttemptAt(), now, UUID.randomUUID().toString(), due.processedAt(), due.lastError())
        events[due.id()] = claimed
        Optional.of(claimed)
    }

    @Override
    boolean saveOutcome(OutboxEvent event) {
        def current = events[event.id()]
        if (current?.status() != OutboxStatus.PROCESSING || current.claimId() != event.claimId()) {
            return false
        }
        events[event.id()] = event
        true
    }

    @Override
    int releaseStuck(Instant claimedBefore) {
        def stuck = events.values().findAll { it.status() == OutboxStatus.PROCESSING && it.claimedAt().isBefore(claimedBefore) }
        stuck.each {
            events[it.id()] = new OutboxEvent(it.id(), it.type(), it.payload(), OutboxStatus.PENDING, it.attempts(),
                    it.createdAt(), it.nextAttemptAt(), it.claimedAt(), null, it.processedAt(), it.lastError())
        }
        stuck.size()
    }

    @Override
    Optional<OutboxEvent> findById(UUID id) {
        Optional.ofNullable(events[id])
    }
}
