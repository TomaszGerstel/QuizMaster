package com.tgerstel.quizmaster.quiz.domain;

import java.math.BigDecimal;

/**
 * A closed Question Kind that scores its own answer against its Answer Key.
 */
public sealed interface AutoScoredQuestion extends QuizQuestion
        permits SingleChoice, MultipleChoice, TrueFalse, NumericAnswer {

    /**
     * Points for the answer, from 0 to {@link #weight()}, with two decimal places.
     * A missing ({@code null}) or empty answer scores 0.
     *
     * @throws QuizValidationException if the answer does not fit this Question
     */
    BigDecimal score(ParticipantAnswer answer);
}
