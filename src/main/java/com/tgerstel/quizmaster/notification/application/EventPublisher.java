package com.tgerstel.quizmaster.notification.application;

/**
 * Port for modules to emit events through the transactional outbox (ADR-0007).
 *
 * <p>Must be called inside the transaction that changes the aggregate: the event is stored atomically with that
 * change and delivered later by the outbox processor. Calling it without an active transaction fails.
 */
public interface EventPublisher {

    /**
     * @param type    event type owned by the publishing module, e.g. {@code "quiz.QuizCreated"}
     * @param payload serialisable payload; the matching {@link EventHandler} receives it back as its payload type
     */
    void publish(String type, Object payload);
}
