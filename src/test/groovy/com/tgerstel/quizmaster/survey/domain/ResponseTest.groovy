package com.tgerstel.quizmaster.survey.domain

import spock.lang.Specification

import static com.tgerstel.quizmaster.survey.domain.SurveyFixtures.*

class ResponseTest extends Specification {

    def "a response cannot start for a #status survey"() {
        given:
        def survey = Survey.restore('id', 'pub', 'a@b.com', 'hash', content(), status, true, false)

        when:
        start(survey)

        then:
        thrown(SurveyStateConflictException)

        where:
        status << [SurveyStatus.DRAFT, SurveyStatus.CLOSED]
    }

    def "respondent data #data keeps #expected from a respondent who sends name and email"() {
        given:
        def survey = published(content([rating()], settings(respondentData: data)))

        when:
        def response = start(survey, new Respondent(' Ann ', 'Ann@Example.com'))

        then:
        response.respondent() == expected
        response.snapshot().anonymous() == anonymous

        where:
        data                          || expected                                  | anonymous
        RespondentData.NONE           || new Respondent(null, null)                | true
        RespondentData.NAME           || new Respondent('Ann', null)               | false
        RespondentData.EMAIL          || new Respondent(null, 'ann@example.com')   | false
        RespondentData.NAME_AND_EMAIL || new Respondent('Ann', 'ann@example.com')  | false
    }

    def "a named survey rejects a respondent without the collected data: #data with #given"() {
        given:
        def survey = published(content([rating()], settings(respondentData: data)))

        when:
        start(survey, given)

        then:
        thrown(SurveyValidationException)

        where:
        data                          | given
        RespondentData.NAME           | Respondent.ANONYMOUS
        RespondentData.EMAIL          | new Respondent('Ann', null)
        RespondentData.EMAIL          | new Respondent(null, 'bad-email')
        RespondentData.NAME_AND_EMAIL | new Respondent(null, 'ann@example.com')
    }

    def "required question #reason is rejected"() {
        given:
        def response = start(published(content([rating('r', true), text('t', false)])))

        when:
        response.submit(answers, NOW)

        then:
        thrown(SurveyValidationException)
        response.status() == ResponseStatus.IN_PROGRESS

        where:
        reason          | answers
        'left out'      | [textAnswer('t', 'only the optional one')]
        'answered empty'| [ratingAnswer('r', null)]
    }

    def "optional questions may be skipped and empty answers are not stored"() {
        given:
        def response = start(published(content([rating('r', true), text('t', false), multipleChoice('m', false)])))

        when:
        response.submit([ratingAnswer('r', 4), textAnswer('t', '   '), choice('m', [])], NOW.plusSeconds(30))

        then:
        response.status() == ResponseStatus.SUBMITTED
        response.submittedAt() == NOW.plusSeconds(30)
        response.answers() == [ratingAnswer('r', 4)]
    }

    def "answers are stored in snapshot order"() {
        given:
        def response = start(published(content([singleChoice('s'), rating('r'), text('t')])))

        when:
        response.submit([textAnswer('t', 'great'), choice('s', ['b']), ratingAnswer('r', 5)], NOW)

        then:
        response.answers()*.questionId() == ['s', 'r', 't']
    }

    def "a response cannot be submitted twice"() {
        given:
        def response = start(published())
        response.submit([], NOW)

        when:
        response.submit([], NOW)

        then:
        thrown(SurveyStateConflictException)
    }

    def "submission is rejected: #reason"() {
        given:
        def response = start(published(content([singleChoice('s'), rating('r', false, 1, 5)])))

        when:
        response.submit(answers, NOW)

        then:
        thrown(SurveyValidationException)

        where:
        reason                    | answers
        'unknown question'        | [ratingAnswer('nope', 1)]
        'question answered twice' | [ratingAnswer('r', 1), ratingAnswer('r', 2)]
        'rating out of bounds'    | [ratingAnswer('r', 9)]
        'wrong answer kind'       | [textAnswer('s', 'a')]
    }

    def "shuffling reorders questions and choice options but never a rating scale"() {
        given:
        def questions = [rating('r1', false, 1, 5)] + (1..6).collect { multipleChoice("m$it") } + [rating('r2', false, 0, 10)]
        def survey = published(content(questions as List<SurveyQuestion>, settings(shuffleQuestions: true, shuffleOptions: true)))

        when:
        def shown = start(survey, Respondent.ANONYMOUS, 11L).snapshot().questions()

        then:
        shown*.id() as Set == questions*.id() as Set
        shown*.id() != questions*.id()
        shown.findAll { it instanceof MultipleChoice }.any { (it as MultipleChoice).options()*.id() != ['a', 'b', 'c', 'd', 'e'] }

        and: 'rating scales keep their bounds and labels'
        shown.find { it.id() == 'r1' } == questions[0]
        shown.find { it.id() == 'r2' } == questions[-1]
    }

    def "without shuffling the snapshot keeps the author's order"() {
        when:
        def shown = start(published(content([singleChoice('s'), rating('r'), text('t')]))).snapshot().questions()

        then:
        shown*.id() == ['s', 'r', 't']
        (shown[0] as SingleChoice).options()*.id() == ['a', 'b', 'c']
    }
}
