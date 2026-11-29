package com.tgerstel.quizmaster.survey.domain

import spock.lang.Specification

import static com.tgerstel.quizmaster.survey.domain.SurveyFixtures.*

class SurveyTest extends Specification {

    def "a new survey is an unconfirmed, unlocked draft with anonymous defaults"() {
        when:
        def survey = Survey.createDraft('id', 'pub', 'Author@Example.com', 'hash', new SurveyContent('Title', null, null, []))

        then:
        survey.status() == SurveyStatus.DRAFT
        !survey.authorConfirmed()
        !survey.locked()
        survey.authorEmail() == 'author@example.com'
        with(survey.content().settings()) {
            respondentData() == RespondentData.NONE
            notifyAuthor() == SurveySettings.AuthorNotification.EACH_RESPONSE
            !shuffleQuestions()
            !shuffleOptions()
        }
    }

    def "a draft can be edited"() {
        given:
        def survey = draft()

        when:
        survey.replaceContent(content([rating('r1'), text('t1')]))

        then:
        survey.content().questions()*.id() == ['r1', 't1']
    }

    def "editing is rejected for a #state survey"() {
        when:
        survey.replaceContent(content())

        then:
        thrown(SurveyStateConflictException)

        where:
        state       | survey
        'published' | published()
        'locked'    | Survey.restore('id', 'pub', 'a@b.com', 'hash', content(), SurveyStatus.DRAFT, true, true)
    }

    def "publishing requires a confirmed author"() {
        when:
        draft().publish()

        then:
        thrown(SurveyStateConflictException)
    }

    def "publishing requires at least one question"() {
        given:
        def survey = draft(content([]))
        survey.confirmAuthor()

        when:
        survey.publish()

        then:
        thrown(SurveyStateConflictException)
    }

    def "a confirmed draft with questions can be published, locked and closed"() {
        given:
        def survey = published()

        when:
        survey.lock()
        survey.lock()
        survey.close()

        then:
        survey.locked()
        survey.status() == SurveyStatus.CLOSED
    }

    def "#transition is rejected from #status"() {
        given:
        def survey = Survey.restore('id', 'pub', 'a@b.com', 'hash', content(), status, true, false)

        when:
        action(survey)

        then:
        thrown(SurveyStateConflictException)

        where:
        transition | status                 | action
        'publish'  | SurveyStatus.PUBLISHED | { Survey s -> s.publish() }
        'publish'  | SurveyStatus.CLOSED    | { Survey s -> s.publish() }
        'close'    | SurveyStatus.DRAFT     | { Survey s -> s.close() }
        'lock'     | SurveyStatus.DRAFT     | { Survey s -> s.lock() }
        'lock'     | SurveyStatus.CLOSED    | { Survey s -> s.lock() }
    }

    def "invalid content is rejected: #reason"() {
        when:
        build()

        then:
        thrown(SurveyValidationException)

        where:
        reason                  | build
        'blank title'           | { new SurveyContent(' ', null, null, []) }
        'duplicate question id' | { content([rating('q'), text('q')]) }
        'invalid author email'  | { Survey.createDraft('id', 'pub', 'nope', 'hash', content()) }
    }
}
