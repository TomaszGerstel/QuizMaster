package com.tgerstel.quizmaster.notification.application;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Handlers of the new outbox by event type. Two handlers for one type are a configuration error caught at startup.
 */
public class EventHandlerRegistry {

    private final Map<String, EventHandler<?>> handlers = new HashMap<>();

    public EventHandlerRegistry(List<EventHandler<?>> handlers) {
        for (EventHandler<?> handler : handlers == null ? List.<EventHandler<?>>of() : handlers) {
            var previous = this.handlers.putIfAbsent(handler.eventType(), handler);
            if (previous != null) {
                throw new IllegalStateException("Two outbox handlers for event type " + handler.eventType() + ": "
                        + previous.getClass().getName() + " and " + handler.getClass().getName());
            }
        }
    }

    public Optional<EventHandler<?>> find(String eventType) {
        return Optional.ofNullable(handlers.get(eventType));
    }
}
