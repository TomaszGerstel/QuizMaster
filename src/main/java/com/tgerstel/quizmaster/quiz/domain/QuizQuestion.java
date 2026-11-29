package com.tgerstel.quizmaster.quiz.domain;

import java.math.BigDecimal;
import java.util.random.RandomGenerator;

/**
 * A Question belonging to one Quiz (ADR-0002), modelled as a sealed hierarchy of Question Kinds (ADR-0006).
 * Closed Kinds are {@link AutoScoredQuestion}s; {@link OpenText} is graded by the Author.
 */
public sealed interface QuizQuestion permits AutoScoredQuestion, OpenText {

    String id();

    String text();

    /** Optional; shown to the Participant after submission when the Quiz reveals answers. */
    String explanation();

    /** Points this Question is worth. */
    BigDecimal weight();

    /**
     * Rejects an answer of the wrong Kind or with content this Question cannot accept
     * (unknown option ids, several options for single choice).
     */
    void checkAnswer(ParticipantAnswer answer);

    /** A copy with options in a random order; Kinds without options return themselves. */
    default QuizQuestion withShuffledOptions(RandomGenerator random) {
        return this;
    }

    static QuizValidationException wrongKind(QuizQuestion question, ParticipantAnswer answer) {
        return new QuizValidationException("Question " + question.id() + " (" + question.getClass().getSimpleName()
                + ") cannot accept " + answer.getClass().getSimpleName());
    }
}
