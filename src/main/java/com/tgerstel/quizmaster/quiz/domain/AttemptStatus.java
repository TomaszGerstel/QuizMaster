package com.tgerstel.quizmaster.quiz.domain;

public enum AttemptStatus {
    /** Started; answers not yet submitted. */
    IN_PROGRESS,
    /** Submitted to an Author-graded Quiz; closed Questions carry provisional points until the Review. */
    AWAITING_REVIEW,
    /** The result is final. */
    FINAL
}
