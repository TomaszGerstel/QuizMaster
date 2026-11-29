package com.tgerstel.quizmaster.access.domain

import spock.lang.Specification

import java.security.SecureRandom

class PublicIdGeneratorTest extends Specification {

    def "a default public id has 12 base62 characters"() {
        expect:
        new PublicIdGenerator().newPublicId() ==~ /[0-9A-Za-z]{12}/
    }

    def "the length is configurable from #length characters"() {
        expect:
        new PublicIdGenerator(new SecureRandom(), length).newPublicId().length() == length

        where:
        length << [10, 16, 24]
    }

    def "a length below 10 is rejected"() {
        when:
        new PublicIdGenerator(new SecureRandom(), 9)

        then:
        thrown(IllegalArgumentException)
    }

    def "ids do not repeat and use the whole base62 alphabet"() {
        given:
        def generator = new PublicIdGenerator()

        when:
        def ids = (1..10_000).collect { generator.newPublicId() }
        def counts = ids.join('').toList().countBy { it }

        then:
        ids.toSet().size() == ids.size()
        counts.keySet() == PublicIdGenerator.ALPHABET.toList().toSet()

        and: 'each character close to the expected 1/62 share (120 000 characters, ~1935 each)'
        counts.values().every { it > 1600 && it < 2300 }
    }
}
