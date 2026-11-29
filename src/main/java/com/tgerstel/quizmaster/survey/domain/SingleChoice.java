package com.tgerstel.quizmaster.survey.domain;

import java.util.List;
import java.util.random.RandomGenerator;

/**
 * The Respondent picks one option; also used for yes/no questions.
 */
public record SingleChoice(String id, String text, boolean required, List<SurveyOption> options)
        implements SurveyQuestion {

    public SingleChoice {
        id = SurveyRules.requireText(id, "Question id");
        text = SurveyRules.requireText(text, "Question text");
        options = SurveyOptions.validate(options, id);
    }

    @Override
    public void checkAnswer(SurveyAnswer answer) {
        var choice = SurveyOptions.requireChoiceAnswer(this, options, answer);
        if (choice.selectedOptionIds().size() > 1) {
            throw new SurveyValidationException("Single-choice question " + id + " accepts one option only");
        }
    }

    @Override
    public SingleChoice withShuffledOptions(RandomGenerator random) {
        return new SingleChoice(id, text, required, SurveyOptions.shuffled(options, random));
    }
}
