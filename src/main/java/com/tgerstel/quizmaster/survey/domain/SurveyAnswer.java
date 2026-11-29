package com.tgerstel.quizmaster.survey.domain;

import java.util.Set;

/**
 * A Respondent's answer to one Survey Question. {@link ChoiceAnswer} serves single and multiple choice.
 */
public sealed interface SurveyAnswer {

    String questionId();

    /** True when nothing was answered; such an answer does not satisfy a required Question. */
    boolean isEmpty();

    record ChoiceAnswer(String questionId, Set<String> selectedOptionIds) implements SurveyAnswer {
        public ChoiceAnswer {
            selectedOptionIds = selectedOptionIds == null ? Set.of() : Set.copyOf(selectedOptionIds);
        }

        @Override
        public boolean isEmpty() {
            return selectedOptionIds.isEmpty();
        }
    }

    record RatingAnswer(String questionId, Integer value) implements SurveyAnswer {
        @Override
        public boolean isEmpty() {
            return value == null;
        }
    }

    record TextAnswer(String questionId, String text) implements SurveyAnswer {
        public TextAnswer {
            text = text == null ? null : text.strip();
        }

        @Override
        public boolean isEmpty() {
            return text == null || text.isEmpty();
        }
    }
}
