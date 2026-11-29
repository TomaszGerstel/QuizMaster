package com.tgerstel.quizmaster.notification.domain

import spock.lang.Specification

import java.time.Duration
import java.time.Instant

class OutboxEventTest extends Specification {

    static final Instant NOW = Instant.parse('2026-11-29T10:00:00Z')

    def policy = RetryPolicy.defaults()

    static OutboxEvent processing(int attempts) {
        new OutboxEvent(UUID.randomUUID(), 'test.type', '{}', OutboxStatus.PROCESSING, attempts, NOW, NOW,
                NOW, 'claim-1', null, null)
    }

    def "a new event is pending and due immediately"() {
        when:
        def event = OutboxEvent.pending(UUID.randomUUID(), 'test.type', '{"a":1}', NOW)

        then:
        event.status() == OutboxStatus.PENDING
        event.attempts() == 0
        event.nextAttemptAt() == NOW
    }

    def "completing records the processing time and clears the error"() {
        when:
        def done = processing(2).complete(NOW + Duration.ofSeconds(1))

        then:
        done.status() == OutboxStatus.COMPLETED
        done.processedAt() == NOW + Duration.ofSeconds(1)
        done.lastError() == null
        done.claimId() == 'claim-1'
    }

    def "a failure with attempts left goes back to pending with backoff"() {
        when:
        def retry = processing(1).fail('boom', NOW, policy)

        then:
        retry.status() == OutboxStatus.PENDING
        retry.nextAttemptAt() == NOW + Duration.ofSeconds(30)
        retry.lastError() == 'boom'
    }

    def "a failure on the last attempt is final"() {
        when:
        def failed = processing(5).fail('boom', NOW, policy)

        then:
        failed.status() == OutboxStatus.FAILED
        failed.lastError() == 'boom'
        failed.processedAt() == NOW
    }

    def "long errors are truncated"() {
        expect:
        processing(1).fail('x' * 5000, NOW, policy).lastError().length() == 2000
    }

    def "only a processing event can be completed or failed"() {
        given:
        def pending = OutboxEvent.pending(UUID.randomUUID(), 'test.type', '{}', NOW)

        when:
        pending.complete(NOW)

        then:
        thrown(IllegalStateException)

        when:
        pending.fail('boom', NOW, policy)

        then:
        thrown(IllegalStateException)
    }
}
