package com.tgerstel.quizmaster.quiz.domain;

import com.tgerstel.quizmaster.quiz.domain.ParticipantAnswer.TextAnswer;

import java.math.BigDecimal;

/**
 * A free-text answer graded by the Author during Review. Allowed only in Author-graded Quizzes (ADR-0003).
 *
 * @param modelAnswer optional guidance visible to the Author only
 */
public record OpenText(
        String id,
        String text,
        String explanation,
        BigDecimal weight,
        String modelAnswer
) implements QuizQuestion {

    public OpenText {
        id = DomainRules.requireText(id, "Question id");
        text = DomainRules.requireText(text, "Question text");
        explanation = DomainRules.optionalText(explanation);
        weight = DomainRules.requireWeight(weight, id);
        modelAnswer = DomainRules.optionalText(modelAnswer);
    }

    @Override
    public void checkAnswer(ParticipantAnswer answer) {
        if (!(answer instanceof TextAnswer)) {
            throw QuizQuestion.wrongKind(this, answer);
        }
    }
}
