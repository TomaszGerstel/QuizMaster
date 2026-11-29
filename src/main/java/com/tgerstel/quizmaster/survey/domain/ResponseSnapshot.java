package com.tgerstel.quizmaster.survey.domain;

import java.util.List;
import java.util.Optional;

/**
 * What the Respondent was shown, frozen when the Response started (ADR-0005): the Questions in the order and
 * option order presented, plus whether the Survey was anonymous at that moment.
 */
public record ResponseSnapshot(boolean anonymous, List<SurveyQuestion> questions) {

    public ResponseSnapshot {
        if (questions == null || questions.isEmpty()) {
            throw new SurveyValidationException("Snapshot needs at least one question");
        }
        questions = List.copyOf(questions);
        SurveyRules.requireUniqueIds(questions, SurveyQuestion::id, "question");
    }

    public Optional<SurveyQuestion> question(String questionId) {
        return questions.stream().filter(q -> q.id().equals(questionId)).findFirst();
    }
}
