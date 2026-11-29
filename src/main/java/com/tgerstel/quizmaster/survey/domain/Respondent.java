package com.tgerstel.quizmaster.survey.domain;

/**
 * The person completing a Survey. Both fields are optional; {@link RespondentData} decides which are kept.
 */
public record Respondent(String name, String email) {

    public static final Respondent ANONYMOUS = new Respondent(null, null);

    public boolean isAnonymous() {
        return name == null && email == null;
    }
}
