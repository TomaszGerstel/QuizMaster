package com.tgerstel.quizmaster.quiz.domain;

import com.tgerstel.quizmaster.quiz.domain.ParticipantAnswer.ChoiceAnswer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;

/**
 * Rules shared by {@link SingleChoice} and {@link MultipleChoice}.
 */
final class ChoiceOptions {

    private static final int MIN_OPTIONS = 2;

    private ChoiceOptions() {
    }

    static List<ChoiceOption> validate(List<ChoiceOption> options, String questionId) {
        if (options == null || options.size() < MIN_OPTIONS) {
            throw new QuizValidationException("Question " + questionId + " needs at least " + MIN_OPTIONS + " options");
        }
        DomainRules.requireUniqueIds(options, ChoiceOption::id, "option");
        return List.copyOf(options);
    }

    static Set<String> correctIds(List<ChoiceOption> options) {
        return options.stream().filter(ChoiceOption::correct).map(ChoiceOption::id).collect(Collectors.toSet());
    }

    static List<ChoiceOption> shuffled(List<ChoiceOption> options, RandomGenerator random) {
        var copy = new ArrayList<>(options);
        Collections.shuffle(copy, random);
        return List.copyOf(copy);
    }

    /** Accepts only a {@link ChoiceAnswer} whose selected ids all belong to the Question. */
    static ChoiceAnswer requireChoiceAnswer(QuizQuestion question, List<ChoiceOption> options, ParticipantAnswer answer) {
        if (!(answer instanceof ChoiceAnswer choice)) {
            throw QuizQuestion.wrongKind(question, answer);
        }
        var known = options.stream().map(ChoiceOption::id).collect(Collectors.toSet());
        if (!known.containsAll(choice.selectedOptionIds())) {
            throw new QuizValidationException("Answer to question " + question.id() + " selects an unknown option");
        }
        return choice;
    }
}
