package com.tgerstel.quizmaster.quiz.domain;

import java.math.BigDecimal;

/**
 * The outcome for one Question of an Attempt.
 *
 * @param answer the Participant's answer, {@code null} when the Question was not answered at all
 * @param points earned points; {@code null} for open-text Questions until the Author's Review
 */
public record QuestionResult(String questionId, ParticipantAnswer answer, BigDecimal points) {
}
