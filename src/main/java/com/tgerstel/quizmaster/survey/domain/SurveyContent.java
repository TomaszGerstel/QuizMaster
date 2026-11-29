package com.tgerstel.quizmaster.survey.domain;

import java.util.List;

/**
 * Everything an Author edits while a Survey is a Draft, validated as a whole.
 *
 * @param questions in the order the Author defined
 */
public record SurveyContent(
        String title,
        String description,
        SurveySettings settings,
        List<SurveyQuestion> questions
) {

    public SurveyContent {
        title = SurveyRules.requireText(title, "Survey title");
        description = SurveyRules.optionalText(description);
        settings = settings == null ? SurveySettings.defaults() : settings;
        questions = questions == null ? List.of() : List.copyOf(questions);
        SurveyRules.requireUniqueIds(questions, SurveyQuestion::id, "question");
    }
}
