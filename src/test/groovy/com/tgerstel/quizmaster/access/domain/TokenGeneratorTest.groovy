package com.tgerstel.quizmaster.access.domain

import spock.lang.Specification

class TokenGeneratorTest extends Specification {

    def generator = new TokenGenerator()

    def "a token is 256 random bits encoded as 43 URL-safe characters"() {
        when:
        def token = generator.newToken()

        then:
        token ==~ /[A-Za-z0-9_-]{43}/
        Base64.urlDecoder.decode(token).length == TokenGenerator.TOKEN_BYTES
        TokenGenerator.TOKEN_BYTES * 8 >= 128
    }

    def "tokens do not repeat and their bytes spread over the whole range"() {
        when:
        def tokens = (1..10_000).collect { generator.newToken() }
        def bytes = tokens.collectMany { Base64.urlDecoder.decode(it) as List }

        then: 'no duplicates'
        tokens.toSet().size() == tokens.size()

        and: 'every byte value occurs, each close to the expected 1/256 share (320 000 bytes, ~1250 per value)'
        def counts = bytes.countBy { it & 0xFF }
        counts.size() == 256
        counts.values().every { it > 1000 && it < 1500 }
    }

    def "a SecureRandom is required"() {
        when:
        new TokenGenerator(null)

        then:
        thrown(IllegalArgumentException)
    }
}
