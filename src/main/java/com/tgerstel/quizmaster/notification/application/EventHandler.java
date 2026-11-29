package com.tgerstel.quizmaster.notification.application;

import java.util.UUID;

/**
 * Handles outbox events of one type. Contributed by modules as Spring beans; at most one handler per type.
 *
 * <p>Delivery is at-least-once: after a crash or a recovered stuck claim, the same event can be handled again.
 * Use {@code eventId} to deduplicate side effects where a repeat matters.
 */
public interface EventHandler<T> {

    String eventType();

    Class<T> payloadType();

    void handle(UUID eventId, T payload) throws Exception;
}
