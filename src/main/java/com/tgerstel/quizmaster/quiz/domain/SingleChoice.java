package com.tgerstel.quizmaster.quiz.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Exactly one option is correct; selecting it earns the full Weight.
 */
public record SingleChoice(
        String id,
        String text,
        String explanation,
        BigDecimal weight,
        List<ChoiceOption> options
) implements AutoScoredQuestion {

    public SingleChoice {
        id = DomainRules.requireText(id, "Question id");
        text = DomainRules.requireText(text, "Question text");
        explanation = DomainRules.optionalText(explanation);
        weight = DomainRules.requireWeight(weight, id);
        options = ChoiceOptions.validate(options, id);
        if (ChoiceOptions.correctIds(options).size() != 1) {
            throw new QuizValidationException("Single-choice question " + id + " needs exactly one correct option");
        }
    }

    @Override
    public void checkAnswer(ParticipantAnswer answer) {
        var choice = ChoiceOptions.requireChoiceAnswer(this, options, answer);
        if (choice.selectedOptionIds().size() > 1) {
            throw new QuizValidationException("Single-choice question " + id + " accepts one option only");
        }
    }

    @Override
    public BigDecimal score(ParticipantAnswer answer) {
        if (answer == null || answer.isEmpty()) {
            return DomainRules.zeroPoints();
        }
        checkAnswer(answer);
        var selected = ((ParticipantAnswer.ChoiceAnswer) answer).selectedOptionIds();
        return selected.equals(ChoiceOptions.correctIds(options)) ? weight : DomainRules.zeroPoints();
    }

    @Override
    public SingleChoice withShuffledOptions(RandomGenerator random) {
        return new SingleChoice(id, text, explanation, weight, ChoiceOptions.shuffled(options, random));
    }
}
