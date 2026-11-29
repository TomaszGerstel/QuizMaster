package com.tgerstel.quizmaster.quiz.domain;

/**
 * The person taking a Quiz. Both fields are optional; {@link ParticipantData} decides which are required.
 */
public record Participant(String name, String email) {

    public static final Participant ANONYMOUS = new Participant(null, null);
}
