package com.tgerstel.quizmaster.quiz.domain;

import java.math.BigDecimal;
import java.util.Set;

/**
 * A Participant's answer to one Quiz Question. The variants mirror the Question Kinds (ADR-0006):
 * {@link ChoiceAnswer} serves single and multiple choice.
 */
public sealed interface ParticipantAnswer {

    String questionId();

    /** True when the Participant left the Question unanswered; such an answer scores 0. */
    boolean isEmpty();

    record ChoiceAnswer(String questionId, Set<String> selectedOptionIds) implements ParticipantAnswer {
        public ChoiceAnswer {
            selectedOptionIds = selectedOptionIds == null ? Set.of() : Set.copyOf(selectedOptionIds);
        }

        @Override
        public boolean isEmpty() {
            return selectedOptionIds.isEmpty();
        }
    }

    record TrueFalseAnswer(String questionId, Boolean value) implements ParticipantAnswer {
        @Override
        public boolean isEmpty() {
            return value == null;
        }
    }

    record NumberAnswer(String questionId, BigDecimal value) implements ParticipantAnswer {
        @Override
        public boolean isEmpty() {
            return value == null;
        }
    }

    record TextAnswer(String questionId, String text) implements ParticipantAnswer {
        @Override
        public boolean isEmpty() {
            return text == null || text.isBlank();
        }
    }
}
