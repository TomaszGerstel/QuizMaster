package com.tgerstel.quizmaster.quiz.domain;

/**
 * The operation is valid in itself but not in the current state, e.g. editing a Locked Quiz,
 * starting an Attempt at a Draft, or submitting an Attempt twice. Adapters map it to 409.
 */
public class QuizStateConflictException extends RuntimeException {

    public QuizStateConflictException(String message) {
        super(message);
    }
}
