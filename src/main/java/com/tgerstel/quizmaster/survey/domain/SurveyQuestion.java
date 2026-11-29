package com.tgerstel.quizmaster.survey.domain;

import java.util.random.RandomGenerator;

/**
 * A Question belonging to one Survey (ADR-0002), modelled as a sealed hierarchy of Question Kinds (ADR-0006).
 * Survey Questions have no Answer Key; a Question may be required.
 */
public sealed interface SurveyQuestion permits SingleChoice, MultipleChoice, RatingScale, Text {

    String id();

    String text();

    boolean required();

    /** Rejects an answer of the wrong Kind or with content this Question cannot accept. */
    void checkAnswer(SurveyAnswer answer);

    /** A copy with options in a random order; Kinds without options (including rating scales) return themselves. */
    default SurveyQuestion withShuffledOptions(RandomGenerator random) {
        return this;
    }

    static SurveyValidationException wrongKind(SurveyQuestion question, SurveyAnswer answer) {
        return new SurveyValidationException("Question " + question.id() + " (" + question.getClass().getSimpleName()
                + ") cannot accept " + answer.getClass().getSimpleName());
    }
}
