package com.tgerstel.quizmaster.notification.application;

import com.tgerstel.quizmaster.notification.domain.OutboxEvent;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

/**
 * Stores events in the outbox as part of the caller's transaction. {@link Propagation#MANDATORY} turns a call
 * outside a transaction into an error instead of a silently non-atomic write.
 */
public class OutboxEventPublisher implements EventPublisher {

    private final OutboxRepository repository;
    private final PayloadSerializer serializer;
    private final Clock clock;

    public OutboxEventPublisher(OutboxRepository repository, PayloadSerializer serializer, Clock clock) {
        this.repository = repository;
        this.serializer = serializer;
        this.clock = clock;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void publish(String type, Object payload) {
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("Event type is required");
        }
        if (payload == null) {
            throw new IllegalArgumentException("Event payload is required");
        }
        repository.insert(OutboxEvent.pending(UUID.randomUUID(), type, serializer.write(payload), clock.instant()));
    }
}
