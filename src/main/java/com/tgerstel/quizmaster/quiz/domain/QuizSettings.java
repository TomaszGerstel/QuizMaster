package com.tgerstel.quizmaster.quiz.domain;

/**
 * Independent settings of a Quiz (decisions Q3, Q12, Q16).
 *
 * @param passThreshold   optional minimum percentage (0–100); without it a Quiz reports a score only
 * @param revealAnswers   whether correct answers and explanations are shown after submission
 * @param shuffleQuestions whether each Attempt gets its own Question order
 * @param shuffleOptions  whether each Attempt gets its own option order in choice Questions
 * @param participantData which personal data is collected from Participants
 */
public record QuizSettings(
        Integer passThreshold,
        boolean revealAnswers,
        boolean shuffleQuestions,
        boolean shuffleOptions,
        ParticipantData participantData
) {

    public QuizSettings {
        if (passThreshold != null && (passThreshold < 0 || passThreshold > 100)) {
            throw new QuizValidationException("Pass threshold must be between 0 and 100");
        }
        if (participantData == null) {
            participantData = ParticipantData.NONE;
        }
    }

    /** Defaults for a new Quiz: no threshold, answers revealed, questions and options shuffled, no personal data. */
    public static QuizSettings defaults() {
        return new QuizSettings(null, true, true, true, ParticipantData.NONE);
    }
}
