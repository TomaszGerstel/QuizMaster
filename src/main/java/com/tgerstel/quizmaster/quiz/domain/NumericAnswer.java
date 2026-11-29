package com.tgerstel.quizmaster.quiz.domain;

import com.tgerstel.quizmaster.quiz.domain.ParticipantAnswer.NumberAnswer;

import java.math.BigDecimal;

/**
 * The Participant types a number; it is correct when within {@code tolerance} of {@code expected} (inclusive).
 */
public record NumericAnswer(
        String id,
        String text,
        String explanation,
        BigDecimal weight,
        BigDecimal expected,
        BigDecimal tolerance
) implements AutoScoredQuestion {

    public NumericAnswer {
        id = DomainRules.requireText(id, "Question id");
        text = DomainRules.requireText(text, "Question text");
        explanation = DomainRules.optionalText(explanation);
        weight = DomainRules.requireWeight(weight, id);
        if (expected == null) {
            throw new QuizValidationException("Numeric question " + id + " needs an expected value");
        }
        tolerance = tolerance == null ? BigDecimal.ZERO : tolerance;
        if (tolerance.signum() < 0) {
            throw new QuizValidationException("Tolerance of question " + id + " must not be negative");
        }
    }

    @Override
    public void checkAnswer(ParticipantAnswer answer) {
        if (!(answer instanceof NumberAnswer)) {
            throw QuizQuestion.wrongKind(this, answer);
        }
    }

    @Override
    public BigDecimal score(ParticipantAnswer answer) {
        if (answer == null || answer.isEmpty()) {
            return DomainRules.zeroPoints();
        }
        checkAnswer(answer);
        var distance = ((NumberAnswer) answer).value().subtract(expected).abs();
        return distance.compareTo(tolerance) <= 0 ? weight : DomainRules.zeroPoints();
    }
}
