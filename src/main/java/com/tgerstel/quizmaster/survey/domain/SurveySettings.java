package com.tgerstel.quizmaster.survey.domain;

/**
 * Settings of a Survey (decisions Q7, Q8, Q16).
 *
 * @param respondentData   which personal data is collected; {@code NONE} means anonymous
 * @param notifyAuthor     whether the Author is emailed about each Response
 * @param shuffleQuestions whether each Response gets its own Question order
 * @param shuffleOptions   whether each Response gets its own option order in choice Questions; rating scales never move
 */
public record SurveySettings(
        RespondentData respondentData,
        AuthorNotification notifyAuthor,
        boolean shuffleQuestions,
        boolean shuffleOptions
) {

    public enum AuthorNotification {
        EACH_RESPONSE,
        NONE
    }

    public SurveySettings {
        respondentData = respondentData == null ? RespondentData.NONE : respondentData;
        notifyAuthor = notifyAuthor == null ? AuthorNotification.EACH_RESPONSE : notifyAuthor;
    }

    /** Defaults for a new Survey: anonymous, Author notified about each Response, nothing shuffled. */
    public static SurveySettings defaults() {
        return new SurveySettings(RespondentData.NONE, AuthorNotification.EACH_RESPONSE, false, false);
    }
}
