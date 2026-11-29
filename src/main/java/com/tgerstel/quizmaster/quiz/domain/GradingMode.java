package com.tgerstel.quizmaster.quiz.domain;

/**
 * How a Quiz is graded (ADR-0003). Chosen while the Quiz is a Draft, fixed once published.
 */
public enum GradingMode {
    /** Closed Question Kinds only; the result is final on submission. */
    AUTO,
    /** Closed and open Question Kinds; the result is final after the Author's Review. */
    AUTHOR_GRADED
}
