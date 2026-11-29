package com.tgerstel.quizmaster.survey.domain

import spock.lang.Specification

import static com.tgerstel.quizmaster.survey.domain.SurveyFixtures.*

class SurveyQuestionTest extends Specification {

    def "invalid question definition is rejected: #reason"() {
        when:
        build()

        then:
        thrown(SurveyValidationException)

        where:
        reason                      | build
        'single choice, one option' | { new SingleChoice('q', 'text', false, options(['a'])) }
        'multiple choice, no options' | { new MultipleChoice('q', 'text', false, []) }
        'duplicate option ids'      | { new SingleChoice('q', 'text', false, options(['a', 'a'])) }
        'scale max equal to min'    | { new RatingScale('q', 'text', false, 3, 3, null, null) }
        'scale max below min'       | { new RatingScale('q', 'text', false, 5, 1, null, null) }
        'blank question text'       | { new Text('q', ' ', false, Text.Length.SHORT) }
        'blank option text'         | { new SurveyOption('a', '') }
    }

    def "rating #value on a #min–#max scale is accepted"() {
        when:
        rating('rating', false, min, max).checkAnswer(ratingAnswer('rating', value))

        then:
        noExceptionThrown()

        where:
        min | max | value
        1   | 5   | 1
        1   | 5   | 3
        1   | 5   | 5
        0   | 10  | 0
        -2  | 2   | -2
        1   | 5   | null // unanswered; "required" is checked by the Response
    }

    def "rating #value on a #min–#max scale is rejected"() {
        when:
        rating('rating', false, min, max).checkAnswer(ratingAnswer('rating', value))

        then:
        thrown(SurveyValidationException)

        where:
        min | max | value
        1   | 5   | 0
        1   | 5   | 6
        0   | 10  | 11
        -2  | 2   | -3
    }

    def "a rating scale is never reordered, even when options are shuffled"() {
        given:
        def scale = rating()

        expect:
        scale.withShuffledOptions(new Random(1)).is(scale)
    }

    def "choice options are shuffled when asked"() {
        given:
        def question = multipleChoice()

        when:
        def shuffled = question.withShuffledOptions(new Random(3)) as MultipleChoice

        then:
        shuffled.options()*.id() as Set == ['a', 'b', 'c', 'd', 'e'] as Set
        shuffled.options()*.id() != ['a', 'b', 'c', 'd', 'e']
    }

    def "#question.class.simpleName rejects an answer of the wrong kind"() {
        when:
        question.checkAnswer(answer)

        then:
        thrown(SurveyValidationException)

        where:
        question         | answer
        singleChoice()   | ratingAnswer('single', 3)
        multipleChoice() | textAnswer('multi', 'a')
        rating()         | choice('rating', ['a'])
        text()           | ratingAnswer('text', 1)
    }

    def "single choice accepts at most one option"() {
        when:
        singleChoice().checkAnswer(choice('single', ['a', 'b']))

        then:
        thrown(SurveyValidationException)
    }

    def "choice questions reject unknown option ids"() {
        when:
        multipleChoice().checkAnswer(choice('multi', ['a', 'zzz']))

        then:
        thrown(SurveyValidationException)
    }

    def "a #length text answer may have up to #max characters"() {
        given:
        def question = text('text', false, length)

        when:
        question.checkAnswer(textAnswer('text', 'x' * max))

        then:
        noExceptionThrown()

        when:
        question.checkAnswer(textAnswer('text', 'x' * (max + 1)))

        then:
        thrown(SurveyValidationException)

        where:
        length            | max
        Text.Length.SHORT | 500
        Text.Length.LONG  | 10_000
    }
}
