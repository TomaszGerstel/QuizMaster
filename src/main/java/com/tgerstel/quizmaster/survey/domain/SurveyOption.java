package com.tgerstel.quizmaster.survey.domain;

/**
 * One option of a choice Survey Question.
 */
public record SurveyOption(String id, String text) {

    public SurveyOption {
        id = SurveyRules.requireText(id, "Option id");
        text = SurveyRules.requireText(text, "Option text");
    }
}
