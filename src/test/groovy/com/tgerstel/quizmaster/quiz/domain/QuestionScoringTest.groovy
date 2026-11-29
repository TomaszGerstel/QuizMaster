package com.tgerstel.quizmaster.quiz.domain

import com.tgerstel.quizmaster.quiz.domain.ParticipantAnswer.NumberAnswer
import com.tgerstel.quizmaster.quiz.domain.ParticipantAnswer.TextAnswer
import com.tgerstel.quizmaster.quiz.domain.ParticipantAnswer.TrueFalseAnswer
import spock.lang.Specification

import static com.tgerstel.quizmaster.quiz.domain.MultipleChoice.Scoring.ALL_OR_NOTHING
import static com.tgerstel.quizmaster.quiz.domain.MultipleChoice.Scoring.PARTIAL_WITH_PENALTY
import static com.tgerstel.quizmaster.quiz.domain.QuizFixtures.*

class QuestionScoringTest extends Specification {

    def "single choice #selected scores #expected"() {
        given:
        def question = singleChoice('single', 2.0)

        expect:
        question.score(choice('single', selected)) == expected

        where:
        selected || expected
        ['a']    || 2.00
        ['b']    || 0.00
        []       || 0.00
    }

    def "single choice rejects more than one selected option"() {
        when:
        singleChoice().score(choice('single', ['a', 'b']))

        then:
        thrown(QuizValidationException)
    }

    def "multiple choice #scoring with #selected scores #expected (correct a,b,c; wrong d,e; weight 3)"() {
        given:
        def question = multipleChoice('multi', 3.0, scoring)

        expect:
        question.score(choice('multi', selected)) == expected

        where:
        scoring              | selected                  || expected
        ALL_OR_NOTHING       | ['a', 'b', 'c']           || 3.00
        ALL_OR_NOTHING       | ['a', 'b']                || 0.00
        ALL_OR_NOTHING       | ['a', 'b', 'c', 'd']      || 0.00
        ALL_OR_NOTHING       | []                        || 0.00
        PARTIAL_WITH_PENALTY | ['a', 'b', 'c']           || 3.00
        PARTIAL_WITH_PENALTY | ['a', 'b']                || 2.00
        PARTIAL_WITH_PENALTY | ['a']                     || 1.00
        PARTIAL_WITH_PENALTY | ['a', 'b', 'c', 'd']      || 2.00
        PARTIAL_WITH_PENALTY | ['a', 'b', 'c', 'd', 'e'] || 1.00
        PARTIAL_WITH_PENALTY | ['a', 'd', 'e']           || 0.00 // more wrong than correct
        PARTIAL_WITH_PENALTY | ['d', 'e']                || 0.00
        PARTIAL_WITH_PENALTY | []                        || 0.00
    }

    def "partial scoring gives 0 for selecting every option when wrong options are at least as many as correct ones"() {
        given:
        def question = multipleChoice('multi', 1.0, PARTIAL_WITH_PENALTY, ['a', 'b'], ['c', 'd'])

        expect:
        question.score(choice('multi', ['a', 'b', 'c', 'd'])) == 0.00
    }

    def "partial scoring with weight #weight and #selected of three correct options scores #expected"() {
        given:
        def question = multipleChoice('multi', weight, PARTIAL_WITH_PENALTY)

        expect:
        question.score(choice('multi', selected)) == expected

        where:
        weight | selected   || expected
        1.0    | ['a']      || 0.33
        1.0    | ['a', 'b'] || 0.67
        1.5    | ['a']      || 0.50
        2.25   | ['a', 'b'] || 1.50
    }

    def "true/false answer #value scores #expected when the statement is true"() {
        expect:
        trueFalse('tf', 1.5, true).score(new TrueFalseAnswer('tf', value)) == expected

        where:
        value || expected
        true  || 1.50
        false || 0.00
        null  || 0.00
    }

    def "numeric answer #value scores #expected for expected 10 with tolerance 0.5"() {
        expect:
        numeric('num', 1.0, 10.0, 0.5).score(new NumberAnswer('num', value)) == expected

        where:
        value  || expected
        10     || 1.00
        10.5   || 1.00 // boundary is inclusive
        9.5    || 1.00
        10.51  || 0.00
        9.49   || 0.00
        null   || 0.00
    }

    def "numeric answer without tolerance requires the exact value regardless of scale"() {
        given:
        def question = numeric('num', 1.0, 10.0, null)

        expect:
        question.score(new NumberAnswer('num', 10.000)) == 1.00
        question.score(new NumberAnswer('num', 10.001)) == 0.00
    }

    def "a missing answer scores 0 for every closed kind"() {
        expect:
        question.score(null) == 0.00

        where:
        question << [singleChoice(), multipleChoice(), trueFalse(), numeric()]
    }

    def "#question.class.simpleName rejects an answer of the wrong kind"() {
        when:
        question.checkAnswer(answer)

        then:
        thrown(QuizValidationException)

        where:
        question       | answer
        singleChoice() | new TrueFalseAnswer('single', true)
        multipleChoice() | new NumberAnswer('multi', 1)
        trueFalse()    | choice('tf', ['a'])
        numeric()      | new TextAnswer('num', '10')
        openText()     | choice('open', ['a'])
    }

    def "choice questions reject unknown option ids"() {
        when:
        multipleChoice().score(choice('multi', ['a', 'zzz']))

        then:
        thrown(QuizValidationException)
    }

    def "invalid question definition is rejected: #reason"() {
        when:
        build()

        then:
        thrown(QuizValidationException)

        where:
        reason                               | build
        'single choice with two correct'     | { new SingleChoice('q', 'text', null, 1.0, options(['a', 'b'], ['c'])) }
        'single choice with no correct'      | { new SingleChoice('q', 'text', null, 1.0, options([], ['a', 'b'])) }
        'only one option'                    | { new SingleChoice('q', 'text', null, 1.0, options(['a'], [])) }
        'duplicate option ids'               | { new MultipleChoice('q', 'text', null, 1.0, options(['a'], ['a']), ALL_OR_NOTHING) }
        'multiple choice with no correct'    | { new MultipleChoice('q', 'text', null, 1.0, options([], ['a', 'b']), ALL_OR_NOTHING) }
        'zero weight'                        | { new TrueFalse('q', 'text', null, 0.0, true) }
        'negative weight'                    | { new TrueFalse('q', 'text', null, -1.0, true) }
        'weight with three decimal places'   | { new TrueFalse('q', 'text', null, 0.125, true) }
        'negative tolerance'                 | { new NumericAnswer('q', 'text', null, 1.0, 5.0, -0.1) }
        'numeric without expected value'     | { new NumericAnswer('q', 'text', null, 1.0, null, 0.0) }
        'blank question text'                | { new OpenText('q', '  ', null, 1.0, null) }
    }

    def "weight defaults to 1"() {
        expect:
        new TrueFalse('q', 'text', null, null, true).weight() == 1.00
    }
}
