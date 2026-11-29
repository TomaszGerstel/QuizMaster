package com.tgerstel.quizmaster.survey.domain;

/**
 * Which personal data the Author collects from Respondents (decision Q7). {@code NONE} makes the Survey anonymous:
 * any identity a Respondent sends is dropped, never stored. Collected fields are required.
 */
public enum RespondentData {
    NONE(false, false),
    NAME(true, false),
    EMAIL(false, true),
    NAME_AND_EMAIL(true, true);

    private final boolean collectsName;
    private final boolean collectsEmail;

    RespondentData(boolean collectsName, boolean collectsEmail) {
        this.collectsName = collectsName;
        this.collectsEmail = collectsEmail;
    }

    public boolean collectsName() {
        return collectsName;
    }

    public boolean collectsEmail() {
        return collectsEmail;
    }

    public boolean isAnonymous() {
        return this == NONE;
    }

    /**
     * Checks the Respondent against this requirement and returns them with only the collected fields.
     */
    public Respondent admit(Respondent respondent) {
        var given = respondent == null ? Respondent.ANONYMOUS : respondent;
        var name = collectsName ? SurveyRules.requireText(given.name(), "Respondent name") : null;
        var email = collectsEmail ? SurveyRules.requireEmail(given.email(), "Respondent email") : null;
        return new Respondent(name, email);
    }
}
