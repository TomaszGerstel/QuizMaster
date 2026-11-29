package com.tgerstel.quizmaster.notification.application

import com.tgerstel.quizmaster.notification.domain.OutboxEvent
import com.tgerstel.quizmaster.notification.domain.OutboxStatus
import com.tgerstel.quizmaster.notification.domain.RetryPolicy
import spock.lang.Specification

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

/**
 * Processor rules on an in-memory repository (no Docker). The Mongo behaviour, transactions and concurrency are
 * covered by OutboxMongoIntegrationTest.
 */
class OutboxProcessorTest extends Specification {

    static final Instant START = Instant.parse('2026-11-29T10:00:00Z')

    def repository = new InMemoryOutboxRepository()
    def serializer = new MapPayloadSerializer()
    def received = []
    Instant now = START
    def clock = new Clock() {
        ZoneOffset getZone() { ZoneOffset.UTC }
        Clock withZone(java.time.ZoneId zone) { this }
        Instant instant() { now }
    }

    def recording = handler('test.recorded') { UUID id, Map payload -> received << [id, payload] }
    def failing = handler('test.failing') { UUID id, Map payload -> throw new IllegalStateException('smtp down') }

    def processor(int batchSize = 50) {
        new OutboxProcessor(repository, new EventHandlerRegistry([recording, failing]), serializer,
                RetryPolicy.defaults(), clock, batchSize, Duration.ofMinutes(5))
    }

    def event(String type, Map payload = [n: 1]) {
        def e = OutboxEvent.pending(UUID.randomUUID(), type, serializer.write(payload), now)
        repository.insert(e)
        e
    }

    def "a due event is delivered with its id and payload, then completed"() {
        given:
        def e = event('test.recorded', [text: 'hello'])

        when:
        def count = processor().processBatch()

        then:
        count == 1
        received == [[e.id(), [text: 'hello']]]
        with(repository.findById(e.id()).get()) {
            status() == OutboxStatus.COMPLETED
            attempts() == 1
            processedAt() == START
        }
    }

    def "a batch stops at the batch size and the rest waits for the next run"() {
        given:
        5.times { event('test.recorded') }

        expect:
        processor(3).processBatch() == 3
        processor(3).processBatch() == 2
        processor(3).processBatch() == 0
        received.size() == 5
    }

    def "a failing handler is retried with backoff and ends FAILED after 5 attempts"() {
        given:
        def e = event('test.failing')
        def p = processor()

        when: 'the first attempt fails'
        p.processBatch()

        then:
        with(repository.findById(e.id()).get()) {
            status() == OutboxStatus.PENDING
            attempts() == 1
            nextAttemptAt() == START + Duration.ofSeconds(30)
            lastError() == 'IllegalStateException: smtp down'
        }

        and: 'it is not retried before its time'
        p.processBatch() == 0

        when: 'each backoff passes and the handler keeps failing'
        [Duration.ofSeconds(30), Duration.ofSeconds(60), Duration.ofMinutes(5), Duration.ofMinutes(15)].each {
            now = now + it
            assert p.processBatch() == 1
        }

        then:
        with(repository.findById(e.id()).get()) {
            status() == OutboxStatus.FAILED
            attempts() == 5
            lastError() == 'IllegalStateException: smtp down'
        }

        when: 'a day later'
        now = now + Duration.ofDays(1)

        then: 'a failed event is never claimed again'
        p.processBatch() == 0
    }

    def "an event without a handler is retried like a failure"() {
        given:
        def e = event('test.unknown')

        when:
        processor().processBatch()

        then:
        with(repository.findById(e.id()).get()) {
            status() == OutboxStatus.PENDING
            lastError().contains('No outbox handler for event type test.unknown')
        }
    }

    def "a stuck claim returns to the queue after the timeout, and the stale outcome is discarded"() {
        given: 'a worker claimed the event and then hung'
        def e = event('test.recorded')
        def stale = repository.claimNext(now).get()

        expect: 'nothing is recovered before the timeout'
        processor().recoverStuck() == 0

        when:
        now = now + Duration.ofMinutes(6)
        def released = processor().recoverStuck()
        processor().processBatch()

        then:
        released == 1
        received*.get(0) == [e.id()]
        repository.findById(e.id()).get().status() == OutboxStatus.COMPLETED

        and: 'the hung worker finishing late cannot overwrite the result'
        !repository.saveOutcome(stale.fail('late failure', now, RetryPolicy.defaults()))
        repository.findById(e.id()).get().status() == OutboxStatus.COMPLETED
    }

    def "two handlers for one type are rejected at startup"() {
        when:
        new EventHandlerRegistry([recording, handler('test.recorded') { UUID id, Map p -> }])

        then:
        def ex = thrown(IllegalStateException)
        ex.message.contains('test.recorded')
    }

    private static EventHandler<Map> handler(String type, Closure action) {
        new EventHandler<Map>() {
            String eventType() { type }

            Class<Map> payloadType() { Map }

            void handle(UUID eventId, Map payload) { action(eventId, payload) }
        }
    }

    static class MapPayloadSerializer implements PayloadSerializer {
        String write(Object payload) { groovy.json.JsonOutput.toJson(payload) }

        def <T> T read(String payload, Class<T> type) { new groovy.json.JsonSlurper().parseText(payload) as T }
    }
}
