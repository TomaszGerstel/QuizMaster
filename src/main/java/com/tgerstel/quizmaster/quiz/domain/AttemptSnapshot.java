package com.tgerstel.quizmaster.quiz.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * What the Participant was shown, frozen when the Attempt started (ADR-0005): the Questions in the order and
 * option order presented, including the Answer Key, plus the grading rules in force at that moment.
 */
public record AttemptSnapshot(
        GradingMode gradingMode,
        Integer passThreshold,
        boolean revealAnswers,
        List<QuizQuestion> questions
) {

    public AttemptSnapshot {
        if (gradingMode == null) {
            throw new QuizValidationException("Snapshot grading mode is required");
        }
        if (questions == null || questions.isEmpty()) {
            throw new QuizValidationException("Snapshot needs at least one question");
        }
        questions = List.copyOf(questions);
        DomainRules.requireUniqueIds(questions, QuizQuestion::id, "question");
    }

    public BigDecimal maxScore() {
        return questions.stream().map(QuizQuestion::weight).reduce(DomainRules.zeroPoints(), BigDecimal::add);
    }

    public Optional<QuizQuestion> question(String questionId) {
        return questions.stream().filter(q -> q.id().equals(questionId)).findFirst();
    }
}
