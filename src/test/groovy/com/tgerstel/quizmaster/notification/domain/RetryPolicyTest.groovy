package com.tgerstel.quizmaster.notification.domain

import spock.lang.Specification

import java.time.Duration
import java.time.Instant

class RetryPolicyTest extends Specification {

    static final Instant FAILED_AT = Instant.parse('2026-11-29T10:00:00Z')

    def policy = RetryPolicy.defaults()

    def "after #attempts attempt(s) another attempt is #allowed"() {
        expect:
        policy.canRetry(attempts) == expected

        where:
        attempts || expected
        1        || true
        4        || true
        5        || false
        6        || false
        allowed = expected ? 'allowed' : 'not allowed'
    }

    def "after attempt #attempts the next one waits #wait"() {
        expect:
        policy.nextAttemptAt(attempts, FAILED_AT) == FAILED_AT + wait

        where:
        attempts || wait
        1        || Duration.ofSeconds(30)
        2        || Duration.ofSeconds(60)
        3        || Duration.ofMinutes(5)
        4        || Duration.ofMinutes(15)
        9        || Duration.ofMinutes(15) // the last step repeats
    }

    def "invalid policies are rejected"() {
        when:
        new RetryPolicy(maxAttempts, backoff)

        then:
        thrown(IllegalArgumentException)

        where:
        maxAttempts | backoff
        0           | [Duration.ofSeconds(1)]
        3           | []
        3           | null
    }
}
