package com.tgerstel.quizmaster.access.domain

import spock.lang.Specification

class TokenHasherTest extends Specification {

    def hasher = new TokenHasher()

    def "hashing is SHA-256 in lowercase hex"() {
        expect: 'the NIST test vector for "abc"'
        hasher.hash('abc') == 'ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad'
    }

    def "hashing is deterministic and distinguishes tokens"() {
        given:
        def token = new TokenGenerator().newToken()

        expect:
        hasher.hash(token) == hasher.hash(token)
        hasher.hash(token) != hasher.hash(token + 'x')
        hasher.hash(token) ==~ /[0-9a-f]{64}/
    }

    def "an empty token cannot be hashed: #token"() {
        when:
        hasher.hash(token)

        then:
        thrown(IllegalArgumentException)

        where:
        token << [null, '']
    }

    def "a token matches only its own hash"() {
        given:
        def token = new TokenGenerator().newToken()
        def stored = hasher.hash(token)

        expect:
        hasher.matches(token, stored)
        hasher.matches(token, stored.toUpperCase()) // hex case does not matter
        !hasher.matches(token + 'x', stored)
        !hasher.matches(new TokenGenerator().newToken(), stored)
    }

    def "missing or malformed input never matches: #reason"() {
        expect:
        !hasher.matches(token, stored)

        where:
        reason                 | token   | stored
        'null token'           | null    | new TokenHasher().hash('abc')
        'empty token'          | ''      | new TokenHasher().hash('abc')
        'null hash'            | 'abc'   | null
        'not hex'              | 'abc'   | 'zz' * 32
        'odd-length hex'       | 'abc'   | 'abc'
        'truncated hash'       | 'abc'   | new TokenHasher().hash('abc').substring(0, 32)
    }
}
