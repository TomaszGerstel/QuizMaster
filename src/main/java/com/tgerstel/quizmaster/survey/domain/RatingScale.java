package com.tgerstel.quizmaster.survey.domain;

import com.tgerstel.quizmaster.survey.domain.SurveyAnswer.RatingAnswer;

/**
 * The Respondent picks a whole number from {@code min} to {@code max}. The scale always keeps its natural order,
 * so it is never shuffled.
 *
 * @param minLabel optional label of the low end, e.g. "poor"
 * @param maxLabel optional label of the high end, e.g. "excellent"
 */
public record RatingScale(
        String id,
        String text,
        boolean required,
        int min,
        int max,
        String minLabel,
        String maxLabel
) implements SurveyQuestion {

    public RatingScale {
        id = SurveyRules.requireText(id, "Question id");
        text = SurveyRules.requireText(text, "Question text");
        if (max <= min) {
            throw new SurveyValidationException("Rating scale " + id + " needs max greater than min");
        }
        minLabel = SurveyRules.optionalText(minLabel);
        maxLabel = SurveyRules.optionalText(maxLabel);
    }

    @Override
    public void checkAnswer(SurveyAnswer answer) {
        if (!(answer instanceof RatingAnswer rating)) {
            throw SurveyQuestion.wrongKind(this, answer);
        }
        if (rating.value() != null && (rating.value() < min || rating.value() > max)) {
            throw new SurveyValidationException(
                    "Rating for question " + id + " must be between " + min + " and " + max);
        }
    }
}
