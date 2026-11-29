package com.tgerstel.quizmaster.quiz.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

/**
 * The Attempt aggregate: one go by a Participant at a Quiz, holding its Snapshot, answers and result.
 *
 * <p>Starting an Attempt does not lock the Quiz by itself; the application service calls {@link Quiz#lock()}
 * in the same transaction (ADR-0005, ADR-0007).
 */
public final class Attempt {

    private final String id;
    private final String quizId;
    private final Participant participant;
    private final AttemptSnapshot snapshot;
    private final String tokenHash;
    private final Instant startedAt;

    private AttemptStatus status;
    private List<QuestionResult> questionResults;
    private AttemptResult result;
    private Instant submittedAt;

    private Attempt(String id, String quizId, Participant participant, AttemptSnapshot snapshot, String tokenHash,
                    Instant startedAt, AttemptStatus status, List<QuestionResult> questionResults,
                    AttemptResult result, Instant submittedAt) {
        this.id = DomainRules.requireText(id, "Attempt id");
        this.quizId = DomainRules.requireText(quizId, "Quiz id");
        this.participant = participant == null ? Participant.ANONYMOUS : participant;
        this.snapshot = snapshot;
        this.tokenHash = DomainRules.requireText(tokenHash, "Attempt token hash");
        this.startedAt = startedAt;
        this.status = status;
        this.questionResults = questionResults == null ? List.of() : List.copyOf(questionResults);
        this.result = result;
        this.submittedAt = submittedAt;
    }

    /**
     * Starts an Attempt at a published Quiz: admits the Participant according to the Quiz's
     * {@link ParticipantData} and freezes the Snapshot, shuffled as the settings require.
     */
    public static Attempt start(String id, Quiz quiz, Participant participant, String tokenHash,
                                RandomGenerator random, Instant now) {
        quiz.requireOpenForAttempts();
        var content = quiz.content();
        var settings = content.settings();
        var admitted = settings.participantData().admit(participant);

        var questions = new ArrayList<>(content.questions());
        if (settings.shuffleQuestions()) {
            Collections.shuffle(questions, random);
        }
        var shown = settings.shuffleOptions()
                ? questions.stream().map(q -> q.withShuffledOptions(random)).toList()
                : List.copyOf(questions);

        var snapshot = new AttemptSnapshot(content.gradingMode(), settings.passThreshold(), settings.revealAnswers(), shown);
        return new Attempt(id, quiz.id(), admitted, snapshot, tokenHash, now, AttemptStatus.IN_PROGRESS,
                List.of(), null, null);
    }

    /** Rebuilds a stored Attempt without applying transitions; for persistence adapters only. */
    public static Attempt restore(String id, String quizId, Participant participant, AttemptSnapshot snapshot,
                                  String tokenHash, Instant startedAt, AttemptStatus status,
                                  List<QuestionResult> questionResults, AttemptResult result, Instant submittedAt) {
        if (snapshot == null || status == null || startedAt == null) {
            throw new QuizValidationException("Stored attempt " + id + " is incomplete");
        }
        return new Attempt(id, quizId, participant, snapshot, tokenHash, startedAt, status, questionResults,
                result, submittedAt);
    }

    /**
     * Submits the answers once. Missing answers score 0. Auto Quizzes become FINAL immediately; Author-graded
     * Quizzes wait for the Review with provisional points for closed Questions.
     */
    public void submit(List<ParticipantAnswer> answers, Instant now) {
        if (status != AttemptStatus.IN_PROGRESS) {
            throw new QuizStateConflictException("Attempt " + id + " has already been submitted");
        }
        var byQuestion = indexAnswers(answers);

        var results = new ArrayList<QuestionResult>();
        var score = DomainRules.zeroPoints();
        for (QuizQuestion question : snapshot.questions()) {
            var answer = byQuestion.get(question.id());
            BigDecimal points = switch (question) {
                case AutoScoredQuestion closed -> closed.score(answer);
                case OpenText open -> null;
            };
            if (points != null) {
                score = score.add(points);
            }
            results.add(new QuestionResult(question.id(), answer, points));
        }

        this.questionResults = List.copyOf(results);
        this.submittedAt = now;
        switch (snapshot.gradingMode()) {
            case AUTO -> {
                this.result = AttemptResult.of(score, snapshot.maxScore(), snapshot.passThreshold());
                this.status = AttemptStatus.FINAL;
            }
            case AUTHOR_GRADED -> this.status = AttemptStatus.AWAITING_REVIEW;
        }
    }

    private Map<String, ParticipantAnswer> indexAnswers(List<ParticipantAnswer> answers) {
        var byQuestion = new HashMap<String, ParticipantAnswer>();
        for (ParticipantAnswer answer : answers == null ? List.<ParticipantAnswer>of() : answers) {
            if (answer == null) {
                continue;
            }
            var question = snapshot.question(answer.questionId()).orElseThrow(() -> new QuizValidationException(
                    "Question " + answer.questionId() + " is not part of attempt " + id));
            if (byQuestion.putIfAbsent(answer.questionId(), answer) != null) {
                throw new QuizValidationException("Question " + answer.questionId() + " was answered more than once");
            }
            question.checkAnswer(answer);
        }
        return byQuestion;
    }

    public String id() {
        return id;
    }

    public String quizId() {
        return quizId;
    }

    public Participant participant() {
        return participant;
    }

    public AttemptSnapshot snapshot() {
        return snapshot;
    }

    public String tokenHash() {
        return tokenHash;
    }

    public Instant startedAt() {
        return startedAt;
    }

    public AttemptStatus status() {
        return status;
    }

    public List<QuestionResult> questionResults() {
        return questionResults;
    }

    /** The final result; {@code null} until the Attempt is FINAL. */
    public AttemptResult result() {
        return result;
    }

    public Instant submittedAt() {
        return submittedAt;
    }
}
