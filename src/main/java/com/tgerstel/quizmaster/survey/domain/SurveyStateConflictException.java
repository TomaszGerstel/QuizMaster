package com.tgerstel.quizmaster.survey.domain;

/**
 * The operation is not allowed in the current state, e.g. editing a Locked Survey or submitting a Response twice.
 * Adapters map it to 409.
 */
public class SurveyStateConflictException extends RuntimeException {

    public SurveyStateConflictException(String message) {
        super(message);
    }
}
