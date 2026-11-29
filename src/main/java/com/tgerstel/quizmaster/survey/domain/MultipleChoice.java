package com.tgerstel.quizmaster.survey.domain;

import java.util.List;
import java.util.random.RandomGenerator;

/**
 * The Respondent picks any number of options.
 */
public record MultipleChoice(String id, String text, boolean required, List<SurveyOption> options)
        implements SurveyQuestion {

    public MultipleChoice {
        id = SurveyRules.requireText(id, "Question id");
        text = SurveyRules.requireText(text, "Question text");
        options = SurveyOptions.validate(options, id);
    }

    @Override
    public void checkAnswer(SurveyAnswer answer) {
        SurveyOptions.requireChoiceAnswer(this, options, answer);
    }

    @Override
    public MultipleChoice withShuffledOptions(RandomGenerator random) {
        return new MultipleChoice(id, text, required, SurveyOptions.shuffled(options, random));
    }
}
