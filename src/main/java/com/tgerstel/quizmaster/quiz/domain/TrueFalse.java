package com.tgerstel.quizmaster.quiz.domain;

import com.tgerstel.quizmaster.quiz.domain.ParticipantAnswer.TrueFalseAnswer;

import java.math.BigDecimal;

/**
 * A statement the Participant marks as true or false.
 */
public record TrueFalse(
        String id,
        String text,
        String explanation,
        BigDecimal weight,
        boolean correctValue
) implements AutoScoredQuestion {

    public TrueFalse {
        id = DomainRules.requireText(id, "Question id");
        text = DomainRules.requireText(text, "Question text");
        explanation = DomainRules.optionalText(explanation);
        weight = DomainRules.requireWeight(weight, id);
    }

    @Override
    public void checkAnswer(ParticipantAnswer answer) {
        if (!(answer instanceof TrueFalseAnswer)) {
            throw QuizQuestion.wrongKind(this, answer);
        }
    }

    @Override
    public BigDecimal score(ParticipantAnswer answer) {
        if (answer == null || answer.isEmpty()) {
            return DomainRules.zeroPoints();
        }
        checkAnswer(answer);
        return ((TrueFalseAnswer) answer).value() == correctValue ? weight : DomainRules.zeroPoints();
    }
}
