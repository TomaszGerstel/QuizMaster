package com.tgerstel.quizmaster.quiz.domain;

/**
 * Which personal data the Author collects from Participants. Collected fields are required;
 * fields that are not collected are discarded even if a Participant sends them.
 */
public enum ParticipantData {
    NONE(false, false),
    NAME(true, false),
    EMAIL(false, true),
    NAME_AND_EMAIL(true, true);

    private final boolean collectsName;
    private final boolean collectsEmail;

    ParticipantData(boolean collectsName, boolean collectsEmail) {
        this.collectsName = collectsName;
        this.collectsEmail = collectsEmail;
    }

    public boolean collectsName() {
        return collectsName;
    }

    public boolean collectsEmail() {
        return collectsEmail;
    }

    /**
     * Checks the Participant against this requirement and returns them with only the collected fields.
     */
    public Participant admit(Participant participant) {
        var given = participant == null ? Participant.ANONYMOUS : participant;
        var name = collectsName ? DomainRules.requireText(given.name(), "Participant name") : null;
        var email = collectsEmail ? DomainRules.requireEmail(given.email(), "Participant email") : null;
        return new Participant(name, email);
    }
}
