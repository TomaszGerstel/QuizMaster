package com.tgerstel.quizmaster.quiz.domain

import com.tgerstel.quizmaster.quiz.domain.ParticipantAnswer.NumberAnswer
import com.tgerstel.quizmaster.quiz.domain.ParticipantAnswer.TextAnswer
import com.tgerstel.quizmaster.quiz.domain.ParticipantAnswer.TrueFalseAnswer
import spock.lang.Specification

import static com.tgerstel.quizmaster.quiz.domain.MultipleChoice.Scoring.PARTIAL_WITH_PENALTY
import static com.tgerstel.quizmaster.quiz.domain.QuizFixtures.*

class AttemptTest extends Specification {

    def "an attempt cannot start at a #status quiz"() {
        given:
        def quiz = Quiz.restore('quiz-1', 'pub', 'a@b.com', 'hash', content(), status, true, false, false)

        when:
        start(quiz)

        then:
        thrown(QuizStateConflictException)

        where:
        status << [QuizStatus.DRAFT, QuizStatus.CLOSED]
    }

    def "participant data #data with #given is rejected"() {
        given:
        def quiz = published(content([singleChoice()], GradingMode.AUTO, settings(participantData: data)))

        when:
        start(quiz, given)

        then:
        thrown(QuizValidationException)

        where:
        data                           | given
        ParticipantData.NAME           | Participant.ANONYMOUS
        ParticipantData.EMAIL          | new Participant('Ann', null)
        ParticipantData.EMAIL          | new Participant(null, 'not-an-email')
        ParticipantData.NAME_AND_EMAIL | new Participant('Ann', null)
    }

    def "only the collected participant data is kept"() {
        given:
        def quiz = published(content([singleChoice()], GradingMode.AUTO, settings(participantData: data)))

        when:
        def attempt = start(quiz, new Participant(' Ann ', 'Ann@Example.com'))

        then:
        attempt.participant() == expected

        where:
        data                           || expected
        ParticipantData.NONE           || new Participant(null, null)
        ParticipantData.NAME           || new Participant('Ann', null)
        ParticipantData.EMAIL          || new Participant(null, 'ann@example.com')
        ParticipantData.NAME_AND_EMAIL || new Participant('Ann', 'ann@example.com')
    }

    def "without shuffling the snapshot keeps the author's order"() {
        given:
        def quiz = published(content([singleChoice('q1'), trueFalse('q2'), numeric('q3')]))

        when:
        def attempt = start(quiz)

        then:
        attempt.snapshot().questions()*.id() == ['q1', 'q2', 'q3']
        (attempt.snapshot().questions()[0] as SingleChoice).options()*.id() == ['a', 'b', 'c']
    }

    def "shuffling produces a stable permutation that keeps the answer key"() {
        given:
        def questions = (1..8).collect { multipleChoice("q$it", 1.0, PARTIAL_WITH_PENALTY) as QuizQuestion }
        def quiz = published(content(questions, GradingMode.AUTO, settings(shuffleQuestions: true, shuffleOptions: true)))

        when:
        def attempt = start(quiz, Participant.ANONYMOUS, 7L)
        def shown = attempt.snapshot().questions()

        then: 'the questions are a permutation of the original ones, in a different order for this seed'
        shown*.id() as Set == questions*.id() as Set
        shown*.id() != questions*.id()

        and: 'reading the snapshot again gives the same order'
        attempt.snapshot().questions()*.id() == shown*.id()

        and: 'options are reordered but every option keeps its correctness'
        shown.every { q ->
            def options = (q as MultipleChoice).options()
            options.findAll { it.correct() }*.id() as Set == ['a', 'b', 'c'] as Set &&
                    options*.id() as Set == ['a', 'b', 'c', 'd', 'e'] as Set
        }
        shown.any { (it as MultipleChoice).options()*.id() != ['a', 'b', 'c', 'd', 'e'] }
    }

    def "submitting an Auto attempt scores every question and becomes final"() {
        given:
        def quiz = published(content(
                [singleChoice('q1', 1.0), multipleChoice('q2', 2.0, PARTIAL_WITH_PENALTY), trueFalse('q3', 3.0), numeric('q4', 4.0)],
                GradingMode.AUTO, settings(passThreshold: 50)))
        def attempt = start(quiz)

        when:
        attempt.submit([
                choice('q1', ['a']),                      // 1.00
                choice('q2', ['a', 'd']),                 // max(0, 1-1)/3 * 2 = 0.00
                new TrueFalseAnswer('q3', true),          // 3.00
                // q4 unanswered                           // 0.00
        ], NOW.plusSeconds(60))

        then:
        attempt.status() == AttemptStatus.FINAL
        attempt.submittedAt() == NOW.plusSeconds(60)
        attempt.questionResults()*.points() == [1.00, 0.00, 3.00, 0.00]
        attempt.questionResults()[3].answer() == null
        with(attempt.result()) {
            score() == 4.00
            maxScore() == 10.00
            percentage() == 40.00
            passed() == false
        }
    }

    def "passed is #expected for threshold #threshold at 40%"() {
        given:
        def quiz = published(content([trueFalse('q1', 2.0), trueFalse('q2', 3.0)], GradingMode.AUTO,
                settings(passThreshold: threshold)))
        def attempt = start(quiz)

        when:
        attempt.submit([new TrueFalseAnswer('q1', true)], NOW)

        then:
        attempt.result().percentage() == 40.00
        attempt.result().passed() == expected

        where:
        threshold || expected
        null      || null
        40        || true
        41        || false
    }

    def "an attempt cannot be submitted twice"() {
        given:
        def attempt = start(published())
        attempt.submit([], NOW)

        when:
        attempt.submit([], NOW)

        then:
        thrown(QuizStateConflictException)
    }

    def "submission is rejected: #reason"() {
        given:
        def attempt = start(published(content([singleChoice('q1'), trueFalse('q2')])))

        when:
        attempt.submit(answers, NOW)

        then:
        thrown(QuizValidationException)
        attempt.status() == AttemptStatus.IN_PROGRESS

        where:
        reason                   | answers
        'unknown question'       | [new TrueFalseAnswer('nope', true)]
        'question answered twice'| [new TrueFalseAnswer('q2', true), new TrueFalseAnswer('q2', false)]
        'wrong answer kind'      | [new NumberAnswer('q2', 1)]
    }

    def "an Author-graded attempt waits for review with provisional points for closed questions"() {
        given:
        def quiz = published(content([singleChoice('q1', 1.0), openText('q2', 2.0)], GradingMode.AUTHOR_GRADED))
        def attempt = start(quiz)

        when:
        attempt.submit([choice('q1', ['a']), new TextAnswer('q2', 'my essay')], NOW)

        then:
        attempt.status() == AttemptStatus.AWAITING_REVIEW
        attempt.questionResults()*.points() == [1.00, null]
        attempt.result() == null
    }

    def "the percentage is always within 0 and 100"() {
        given:
        def random = new Random(2026)

        expect:
        500.times {
            def questions = randomQuestions(random)
            def attempt = start(published(content(questions, GradingMode.AUTO, settings(passThreshold: 50))), Participant.ANONYMOUS, random.nextLong())
            attempt.submit(randomAnswers(attempt.snapshot().questions(), random), NOW)
            def percentage = attempt.result().percentage()
            assert percentage >= 0 && percentage <= 100
            assert attempt.result().score() <= attempt.result().maxScore()
        }
    }

    private static List<QuizQuestion> randomQuestions(Random random) {
        (1..(1 + random.nextInt(6))).collect { n ->
            def weight = new BigDecimal(1 + random.nextInt(400)).movePointLeft(2)
            switch (random.nextInt(4)) {
                case 0: return singleChoice("q$n", weight)
                case 1: return multipleChoice("q$n", weight,
                        random.nextBoolean() ? PARTIAL_WITH_PENALTY : MultipleChoice.Scoring.ALL_OR_NOTHING,
                        ['a', 'b', 'c'].take(1 + random.nextInt(3)), ['d', 'e', 'f'].take(1 + random.nextInt(3)))
                case 2: return trueFalse("q$n", weight, random.nextBoolean())
                default: return numeric("q$n", weight, 5.0, 1.0)
            }
        } as List<QuizQuestion>
    }

    private static List<ParticipantAnswer> randomAnswers(List<QuizQuestion> questions, Random random) {
        questions.findAll { random.nextInt(5) > 0 }.collect { QuizQuestion q ->
            switch (q) {
                case SingleChoice: return choice(q.id(), [(q as SingleChoice).options()[random.nextInt(3)].id()])
                case MultipleChoice:
                    def ids = (q as MultipleChoice).options()*.id()
                    return choice(q.id(), ids.findAll { random.nextBoolean() })
                case TrueFalse: return new TrueFalseAnswer(q.id(), random.nextBoolean())
                default: return new NumberAnswer(q.id(), new BigDecimal(random.nextInt(11)))
            }
        } as List<ParticipantAnswer>
    }
}
