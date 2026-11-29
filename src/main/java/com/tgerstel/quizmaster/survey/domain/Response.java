package com.tgerstel.quizmaster.survey.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

/**
 * The Response aggregate: one completion of a Survey by a Respondent, holding its Snapshot and answers.
 *
 * <p>Starting a Response does not lock the Survey by itself; the application service calls {@link Survey#lock()}
 * in the same transaction (ADR-0005, ADR-0007).
 */
public final class Response {

    private final String id;
    private final String surveyId;
    private final Respondent respondent;
    private final ResponseSnapshot snapshot;
    private final String tokenHash;
    private final Instant startedAt;

    private ResponseStatus status;
    private List<SurveyAnswer> answers;
    private Instant submittedAt;

    private Response(String id, String surveyId, Respondent respondent, ResponseSnapshot snapshot, String tokenHash,
                     Instant startedAt, ResponseStatus status, List<SurveyAnswer> answers, Instant submittedAt) {
        this.id = SurveyRules.requireText(id, "Response id");
        this.surveyId = SurveyRules.requireText(surveyId, "Survey id");
        this.respondent = respondent == null ? Respondent.ANONYMOUS : respondent;
        this.snapshot = snapshot;
        this.tokenHash = SurveyRules.requireText(tokenHash, "Response token hash");
        this.startedAt = startedAt;
        this.status = status;
        this.answers = answers == null ? List.of() : List.copyOf(answers);
        this.submittedAt = submittedAt;
    }

    /**
     * Starts a Response to a published Survey: admits the Respondent according to {@link RespondentData}
     * (an anonymous Survey drops any identity) and freezes the Snapshot, shuffled as the settings require.
     */
    public static Response start(String id, Survey survey, Respondent respondent, String tokenHash,
                                 RandomGenerator random, Instant now) {
        survey.requireOpenForResponses();
        var content = survey.content();
        var settings = content.settings();
        var admitted = settings.respondentData().admit(respondent);

        var questions = new ArrayList<>(content.questions());
        if (settings.shuffleQuestions()) {
            Collections.shuffle(questions, random);
        }
        var shown = settings.shuffleOptions()
                ? questions.stream().map(q -> q.withShuffledOptions(random)).toList()
                : List.copyOf(questions);

        var snapshot = new ResponseSnapshot(settings.respondentData().isAnonymous(), shown);
        return new Response(id, survey.id(), admitted, snapshot, tokenHash, now, ResponseStatus.IN_PROGRESS,
                List.of(), null);
    }

    /** Rebuilds a stored Response without applying transitions; for persistence adapters only. */
    public static Response restore(String id, String surveyId, Respondent respondent, ResponseSnapshot snapshot,
                                   String tokenHash, Instant startedAt, ResponseStatus status,
                                   List<SurveyAnswer> answers, Instant submittedAt) {
        if (snapshot == null || status == null || startedAt == null) {
            throw new SurveyValidationException("Stored response " + id + " is incomplete");
        }
        return new Response(id, surveyId, respondent, snapshot, tokenHash, startedAt, status, answers, submittedAt);
    }

    /**
     * Submits the answers once. Every required Question needs a non-empty answer. Empty answers to optional
     * Questions are not stored.
     */
    public void submit(List<SurveyAnswer> givenAnswers, Instant now) {
        if (status != ResponseStatus.IN_PROGRESS) {
            throw new SurveyStateConflictException("Response " + id + " has already been submitted");
        }
        var byQuestion = indexAnswers(givenAnswers);

        var stored = new ArrayList<SurveyAnswer>();
        for (SurveyQuestion question : snapshot.questions()) {
            var answer = byQuestion.get(question.id());
            boolean answered = answer != null && !answer.isEmpty();
            if (question.required() && !answered) {
                throw new SurveyValidationException("Question " + question.id() + " is required");
            }
            if (answered) {
                stored.add(answer);
            }
        }

        this.answers = List.copyOf(stored);
        this.submittedAt = now;
        this.status = ResponseStatus.SUBMITTED;
    }

    private Map<String, SurveyAnswer> indexAnswers(List<SurveyAnswer> givenAnswers) {
        var byQuestion = new HashMap<String, SurveyAnswer>();
        for (SurveyAnswer answer : givenAnswers == null ? List.<SurveyAnswer>of() : givenAnswers) {
            if (answer == null) {
                continue;
            }
            var question = snapshot.question(answer.questionId()).orElseThrow(() -> new SurveyValidationException(
                    "Question " + answer.questionId() + " is not part of response " + id));
            if (byQuestion.putIfAbsent(answer.questionId(), answer) != null) {
                throw new SurveyValidationException("Question " + answer.questionId() + " was answered more than once");
            }
            question.checkAnswer(answer);
        }
        return byQuestion;
    }

    public String id() {
        return id;
    }

    public String surveyId() {
        return surveyId;
    }

    public Respondent respondent() {
        return respondent;
    }

    public ResponseSnapshot snapshot() {
        return snapshot;
    }

    public String tokenHash() {
        return tokenHash;
    }

    public Instant startedAt() {
        return startedAt;
    }

    public ResponseStatus status() {
        return status;
    }

    /** Non-empty answers in Snapshot order. */
    public List<SurveyAnswer> answers() {
        return answers;
    }

    public Instant submittedAt() {
        return submittedAt;
    }
}
