package com.tgerstel.quizmaster.configuration

import groovy.json.JsonSlurper
import spock.lang.Specification

class LogSanitizerTest extends Specification {

    def "JSON field #field is masked"() {
        when:
        def json = new JsonSlurper().parseText(LogSanitizer.sanitize("""{"$field":"s3cr3t","title":"Java"}"""))

        then:
        json[field] == '***'
        json.title == 'Java'

        where:
        field << ['token', 'attemptToken', 'adminToken', 'resultToken', 'platformSecret', 'password', 'PASSWORD', 'pass', 'pwd']
    }

    def "sensitive fields are masked in nested objects and arrays"() {
        when:
        def json = new JsonSlurper().parseText(LogSanitizer.sanitize(
                '{"attempt":{"attemptToken":"t1","answers":[{"questionId":"q1","adminToken":"t2"}]}}'))

        then:
        json.attempt.attemptToken == '***'
        json.attempt.answers[0].adminToken == '***'
        json.attempt.answers[0].questionId == 'q1'
    }

    def "fields that merely start like a secret are kept: #field"() {
        expect:
        new JsonSlurper().parseText(LogSanitizer.sanitize("""{"$field":42}"""))[field] == 42

        where:
        field << ['passThreshold', 'passed', 'title']
    }

    def "query string #query becomes #expected"() {
        expect:
        LogSanitizer.sanitizeQuery(query) == expected

        where:
        query                              || expected
        'token=abc123&page=2'              || 'token=***&page=2'
        'page=2&attemptToken=abc'          || 'page=2&attemptToken=***'
        'X-Admin-Token=abc'                || 'X-Admin-Token=***'
        'passThreshold=60'                 || 'passThreshold=60'
        null                               || null
    }

    def "non-JSON bodies are masked by pattern"() {
        expect:
        LogSanitizer.sanitize('adminToken=abc&title=Java') == 'adminToken=***&title=Java'
        LogSanitizer.sanitize('broken {"attemptToken": "abc"') == 'broken {"attemptToken":"***"'
    }

    def "header #header is #outcome"() {
        expect:
        LogSanitizer.headerValue(header, 'value') == expected

        where:
        header              || expected
        'X-Admin-Token'     || '***'
        'x-attempt-token'   || '***'
        'X-Platform-Secret' || '***'
        'Authorization'     || '***'
        'Cookie'            || '***'
        'X-Correlation-Id'  || 'value'
        'Content-Type'      || 'value'
        outcome = expected == '***' ? 'masked' : 'kept'
    }
}
