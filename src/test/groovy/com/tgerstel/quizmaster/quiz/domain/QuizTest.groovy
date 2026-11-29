package com.tgerstel.quizmaster.quiz.domain

import spock.lang.Specification

import static com.tgerstel.quizmaster.quiz.domain.QuizFixtures.*

class QuizTest extends Specification {

    def "a new quiz is an unconfirmed, unlocked draft"() {
        when:
        def quiz = draft()

        then:
        quiz.status() == QuizStatus.DRAFT
        !quiz.authorConfirmed()
        !quiz.locked()
        !quiz.featured()
        quiz.authorEmail() == 'author@example.com'
    }

    def "a draft can be edited, including its grading mode"() {
        given:
        def quiz = draft()

        when:
        quiz.replaceContent(content([singleChoice(), openText()], GradingMode.AUTHOR_GRADED))

        then:
        quiz.content().gradingMode() == GradingMode.AUTHOR_GRADED
        quiz.content().questions()*.id() == ['single', 'open']
    }

    def "a published quiz cannot be edited"() {
        given:
        def quiz = published()

        when:
        quiz.replaceContent(content())

        then:
        thrown(QuizStateConflictException)
    }

    def "a locked quiz cannot be edited"() {
        given:
        def quiz = Quiz.restore('quiz-1', 'pub123abcd', 'a@b.com', 'hash', content(), QuizStatus.DRAFT, true, true, false)

        when:
        quiz.replaceContent(content())

        then:
        thrown(QuizStateConflictException)
    }

    def "publishing requires a confirmed author"() {
        when:
        draft().publish()

        then:
        thrown(QuizStateConflictException)
    }

    def "publishing requires at least one question"() {
        given:
        def quiz = draft(content([]))
        quiz.confirmAuthor()

        when:
        quiz.publish()

        then:
        thrown(QuizStateConflictException)
    }

    def "a confirmed draft with questions can be published, then closed"() {
        given:
        def quiz = draft()
        quiz.confirmAuthor()

        when:
        quiz.publish()

        then:
        quiz.status() == QuizStatus.PUBLISHED

        when:
        quiz.close()

        then:
        quiz.status() == QuizStatus.CLOSED
    }

    def "#transition is rejected from #status"() {
        given:
        def quiz = Quiz.restore('quiz-1', 'pub123abcd', 'a@b.com', 'hash', content(), status, true, false, false)

        when:
        action(quiz)

        then:
        thrown(QuizStateConflictException)

        where:
        transition | status               | action
        'publish'  | QuizStatus.PUBLISHED | { Quiz q -> q.publish() }
        'publish'  | QuizStatus.CLOSED    | { Quiz q -> q.publish() }
        'close'    | QuizStatus.DRAFT     | { Quiz q -> q.close() }
        'close'    | QuizStatus.CLOSED    | { Quiz q -> q.close() }
        'lock'     | QuizStatus.DRAFT     | { Quiz q -> q.lock() }
        'lock'     | QuizStatus.CLOSED    | { Quiz q -> q.lock() }
    }

    def "locking a published quiz is idempotent"() {
        given:
        def quiz = published()

        when:
        quiz.lock()
        quiz.lock()

        then:
        quiz.locked()
    }

    def "open-text questions are rejected in an Auto quiz"() {
        when:
        content([singleChoice(), openText()], GradingMode.AUTO)

        then:
        thrown(QuizValidationException)
    }

    def "invalid content is rejected: #reason"() {
        when:
        build()

        then:
        thrown(QuizValidationException)

        where:
        reason                  | build
        'blank title'           | { new QuizContent(' ', null, GradingMode.AUTO, null, []) }
        'missing grading mode'  | { new QuizContent('Title', null, null, null, []) }
        'duplicate question id' | { content([singleChoice('q'), trueFalse('q')]) }
        'pass threshold > 100'  | { settings(passThreshold: 101) }
        'pass threshold < 0'    | { settings(passThreshold: -1) }
        'invalid author email'  | { Quiz.createDraft('id', 'pub', 'not-an-email', 'hash', content()) }
    }
}
