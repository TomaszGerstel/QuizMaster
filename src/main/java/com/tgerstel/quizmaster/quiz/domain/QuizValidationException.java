package com.tgerstel.quizmaster.quiz.domain;

/**
 * Input breaks a rule of the quiz domain, e.g. a Question without a correct option,
 * an open-text Question in an Auto Quiz, or an answer of the wrong Kind.
 * Adapters map it to 400.
 */
public class QuizValidationException extends RuntimeException {

    public QuizValidationException(String message) {
        super(message);
    }
}
