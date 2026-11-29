package com.tgerstel.quizmaster.notification.application;

import com.tgerstel.quizmaster.notification.domain.OutboxEvent;
import com.tgerstel.quizmaster.notification.domain.RetryPolicy;
import lombok.extern.slf4j.Slf4j;

import java.time.Clock;
import java.time.Duration;

/**
 * Delivers outbox events to their handlers (ADR-0007): claims events atomically, one at a time, up to a batch size
 * per run; retries failures with backoff; and returns stuck claims to the queue. Safe to run on several threads or
 * instances at once.
 */
@Slf4j
public class OutboxProcessor {

    private final OutboxRepository repository;
    private final EventHandlerRegistry handlers;
    private final PayloadSerializer serializer;
    private final RetryPolicy retryPolicy;
    private final Clock clock;
    private final int batchSize;
    private final Duration stuckTimeout;

    public OutboxProcessor(OutboxRepository repository, EventHandlerRegistry handlers, PayloadSerializer serializer,
                           RetryPolicy retryPolicy, Clock clock, int batchSize, Duration stuckTimeout) {
        if (batchSize < 1) {
            throw new IllegalArgumentException("Batch size must be positive");
        }
        if (stuckTimeout == null || stuckTimeout.isNegative() || stuckTimeout.isZero()) {
            throw new IllegalArgumentException("Stuck timeout must be positive");
        }
        this.repository = repository;
        this.handlers = handlers;
        this.serializer = serializer;
        this.retryPolicy = retryPolicy;
        this.clock = clock;
        this.batchSize = batchSize;
        this.stuckTimeout = stuckTimeout;
    }

    /**
     * Handles due events until the queue is empty or the batch size is reached.
     *
     * @return how many events were claimed
     */
    public int processBatch() {
        int processed = 0;
        while (processed < batchSize) {
            var claimed = repository.claimNext(clock.instant());
            if (claimed.isEmpty()) {
                break;
            }
            deliver(claimed.get());
            processed++;
        }
        return processed;
    }

    /** Returns events whose claim is older than the stuck timeout to PENDING. */
    public int recoverStuck() {
        int released = repository.releaseStuck(clock.instant().minus(stuckTimeout));
        if (released > 0) {
            log.warn("Returned {} stuck outbox event(s) to the queue", released);
        }
        return released;
    }

    private void deliver(OutboxEvent event) {
        OutboxEvent outcome;
        try {
            dispatch(event);
            outcome = event.complete(clock.instant());
            log.info("Outbox event {} ({}) handled after {} attempt(s)", event.id(), event.type(), event.attempts());
        } catch (Exception e) {
            outcome = event.fail(describe(e), clock.instant(), retryPolicy);
            log.error("Outbox event {} ({}) failed on attempt {}; now {}",
                    event.id(), event.type(), event.attempts(), outcome.status(), e);
        }
        if (!repository.saveOutcome(outcome)) {
            log.warn("Outbox event {} was reclaimed while being handled; outcome {} discarded",
                    event.id(), outcome.status());
        }
    }

    private void dispatch(OutboxEvent event) throws Exception {
        var handler = handlers.find(event.type())
                .orElseThrow(() -> new IllegalStateException("No outbox handler for event type " + event.type()));
        invoke(handler, event);
    }

    private <T> void invoke(EventHandler<T> handler, OutboxEvent event) throws Exception {
        handler.handle(event.id(), serializer.read(event.payload(), handler.payloadType()));
    }

    private static String describe(Exception e) {
        return e.getClass().getSimpleName() + ": " + e.getMessage();
    }
}
