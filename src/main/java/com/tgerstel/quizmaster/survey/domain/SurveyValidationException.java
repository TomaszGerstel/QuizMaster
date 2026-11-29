package com.tgerstel.quizmaster.survey.domain;

/**
 * Input breaks a rule of the survey domain, e.g. a scale whose max is not above its min, or a missing answer
 * to a required Question. Adapters map it to 400.
 */
public class SurveyValidationException extends RuntimeException {

    public SurveyValidationException(String message) {
        super(message);
    }
}
