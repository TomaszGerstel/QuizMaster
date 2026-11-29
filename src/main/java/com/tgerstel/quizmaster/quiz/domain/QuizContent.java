package com.tgerstel.quizmaster.quiz.domain;

import java.util.List;

/**
 * Everything an Author edits while a Quiz is a Draft. Validated as a whole, so a Quiz never holds
 * content that contradicts its Grading Mode.
 *
 * @param questions in the order the Author defined
 */
public record QuizContent(
        String title,
        String description,
        GradingMode gradingMode,
        QuizSettings settings,
        List<QuizQuestion> questions
) {

    public QuizContent {
        title = DomainRules.requireText(title, "Quiz title");
        description = DomainRules.optionalText(description);
        if (gradingMode == null) {
            throw new QuizValidationException("Grading mode is required");
        }
        settings = settings == null ? QuizSettings.defaults() : settings;
        questions = questions == null ? List.of() : List.copyOf(questions);
        DomainRules.requireUniqueIds(questions, QuizQuestion::id, "question");
        requireKindsAllowedBy(gradingMode, questions);
    }

    /** The only compatibility rule left after ADR-0003: open text needs an Author to grade it. */
    private static void requireKindsAllowedBy(GradingMode gradingMode, List<QuizQuestion> questions) {
        if (gradingMode == GradingMode.AUTO) {
            questions.stream()
                    .filter(OpenText.class::isInstance)
                    .findFirst()
                    .ifPresent(q -> {
                        throw new QuizValidationException(
                                "Open-text question " + q.id() + " is allowed only in an Author-graded quiz");
                    });
        }
    }
}
