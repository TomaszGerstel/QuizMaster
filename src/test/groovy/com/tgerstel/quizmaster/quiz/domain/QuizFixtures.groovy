package com.tgerstel.quizmaster.quiz.domain

import java.time.Instant

/**
 * Builders for quiz-domain tests.
 */
class QuizFixtures {

    static final Instant NOW = Instant.parse('2026-11-29T10:00:00Z')

    static List<ChoiceOption> options(List<String> correct, List<String> wrong) {
        correct.collect { new ChoiceOption(it, "option $it", true) } + wrong.collect { new ChoiceOption(it, "option $it", false) }
    }

    static SingleChoice singleChoice(String id = 'single', BigDecimal weight = 1.0) {
        new SingleChoice(id, 'Pick one', 'because', weight, options(['a'], ['b', 'c']))
    }

    static MultipleChoice multipleChoice(String id = 'multi', BigDecimal weight = 1.0,
                                         MultipleChoice.Scoring scoring = MultipleChoice.Scoring.ALL_OR_NOTHING,
                                         List<String> correct = ['a', 'b', 'c'], List<String> wrong = ['d', 'e']) {
        new MultipleChoice(id, 'Pick some', null, weight, options(correct, wrong), scoring)
    }

    static TrueFalse trueFalse(String id = 'tf', BigDecimal weight = 1.0, boolean correct = true) {
        new TrueFalse(id, 'Is it true?', null, weight, correct)
    }

    static NumericAnswer numeric(String id = 'num', BigDecimal weight = 1.0,
                                 BigDecimal expected = 10.0, BigDecimal tolerance = 0.5) {
        new NumericAnswer(id, 'How much?', null, weight, expected, tolerance)
    }

    static OpenText openText(String id = 'open', BigDecimal weight = 2.0) {
        new OpenText(id, 'Explain', null, weight, 'model answer')
    }

    static QuizSettings settings(Map overrides = [:]) {
        new QuizSettings(
                overrides.containsKey('passThreshold') ? overrides.passThreshold as Integer : null,
                overrides.revealAnswers != null ? overrides.revealAnswers : true,
                overrides.shuffleQuestions != null ? overrides.shuffleQuestions : false,
                overrides.shuffleOptions != null ? overrides.shuffleOptions : false,
                (overrides.participantData ?: ParticipantData.NONE) as ParticipantData)
    }

    static QuizContent content(List<QuizQuestion> questions = [singleChoice()],
                               GradingMode mode = GradingMode.AUTO,
                               QuizSettings settings = settings()) {
        new QuizContent('Java basics', 'A short quiz', mode, settings, questions)
    }

    static Quiz draft(QuizContent content = content()) {
        Quiz.createDraft('quiz-1', 'pub123abcd', 'Author@Example.com', 'admin-hash', content)
    }

    static Quiz published(QuizContent content = content()) {
        def quiz = draft(content)
        quiz.confirmAuthor()
        quiz.publish()
        quiz
    }

    static Attempt start(Quiz quiz, Participant participant = Participant.ANONYMOUS, long seed = 42L) {
        Attempt.start('attempt-1', quiz, participant, 'attempt-hash', new Random(seed), NOW)
    }

    static ParticipantAnswer.ChoiceAnswer choice(String questionId, Collection<String> selected) {
        new ParticipantAnswer.ChoiceAnswer(questionId, selected as Set)
    }
}
