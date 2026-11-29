package com.tgerstel.quizmaster.survey.domain;

import com.tgerstel.quizmaster.survey.domain.SurveyAnswer.ChoiceAnswer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;

/**
 * Rules shared by the survey's {@link SingleChoice} and {@link MultipleChoice}.
 */
final class SurveyOptions {

    private static final int MIN_OPTIONS = 2;

    private SurveyOptions() {
    }

    static List<SurveyOption> validate(List<SurveyOption> options, String questionId) {
        if (options == null || options.size() < MIN_OPTIONS) {
            throw new SurveyValidationException("Question " + questionId + " needs at least " + MIN_OPTIONS + " options");
        }
        SurveyRules.requireUniqueIds(options, SurveyOption::id, "option");
        return List.copyOf(options);
    }

    static List<SurveyOption> shuffled(List<SurveyOption> options, RandomGenerator random) {
        var copy = new ArrayList<>(options);
        Collections.shuffle(copy, random);
        return List.copyOf(copy);
    }

    static ChoiceAnswer requireChoiceAnswer(SurveyQuestion question, List<SurveyOption> options, SurveyAnswer answer) {
        if (!(answer instanceof ChoiceAnswer choice)) {
            throw SurveyQuestion.wrongKind(question, answer);
        }
        var known = options.stream().map(SurveyOption::id).collect(Collectors.toSet());
        if (!known.containsAll(choice.selectedOptionIds())) {
            throw new SurveyValidationException("Answer to question " + question.id() + " selects an unknown option");
        }
        return choice;
    }
}
