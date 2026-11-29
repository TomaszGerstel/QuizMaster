package com.tgerstel.quizmaster.quiz.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * One or more options are correct. Scored all-or-nothing or partially with a penalty for wrong picks (decision Q10).
 */
public record MultipleChoice(
        String id,
        String text,
        String explanation,
        BigDecimal weight,
        List<ChoiceOption> options,
        Scoring scoring
) implements AutoScoredQuestion {

    public enum Scoring {
        /** Full Weight only when exactly the correct options are selected. */
        ALL_OR_NOTHING,
        /** {@code max(0, (correctSelected − wrongSelected) / correctCount) × weight}. */
        PARTIAL_WITH_PENALTY
    }

    public MultipleChoice {
        id = DomainRules.requireText(id, "Question id");
        text = DomainRules.requireText(text, "Question text");
        explanation = DomainRules.optionalText(explanation);
        weight = DomainRules.requireWeight(weight, id);
        options = ChoiceOptions.validate(options, id);
        scoring = scoring == null ? Scoring.ALL_OR_NOTHING : scoring;
        if (ChoiceOptions.correctIds(options).isEmpty()) {
            throw new QuizValidationException("Multiple-choice question " + id + " needs at least one correct option");
        }
    }

    @Override
    public void checkAnswer(ParticipantAnswer answer) {
        ChoiceOptions.requireChoiceAnswer(this, options, answer);
    }

    @Override
    public BigDecimal score(ParticipantAnswer answer) {
        if (answer == null || answer.isEmpty()) {
            return DomainRules.zeroPoints();
        }
        checkAnswer(answer);
        var selected = ((ParticipantAnswer.ChoiceAnswer) answer).selectedOptionIds();
        var correct = ChoiceOptions.correctIds(options);

        return switch (scoring) {
            case ALL_OR_NOTHING -> selected.equals(correct) ? weight : DomainRules.zeroPoints();
            case PARTIAL_WITH_PENALTY -> {
                long correctSelected = selected.stream().filter(correct::contains).count();
                long wrongSelected = selected.size() - correctSelected;
                long net = Math.max(0, correctSelected - wrongSelected);
                yield weight.multiply(BigDecimal.valueOf(net))
                        .divide(BigDecimal.valueOf(correct.size()), DomainRules.POINTS_SCALE, RoundingMode.HALF_UP);
            }
        };
    }

    @Override
    public MultipleChoice withShuffledOptions(RandomGenerator random) {
        return new MultipleChoice(id, text, explanation, weight, ChoiceOptions.shuffled(options, random), scoring);
    }
}
