package com.tgerstel.quizmaster.survey.domain;

import com.tgerstel.quizmaster.survey.domain.SurveyAnswer.TextAnswer;

/**
 * A free-text answer, short (one line) or long (paragraphs).
 */
public record Text(String id, String text, boolean required, Length length) implements SurveyQuestion {

    public enum Length {
        SHORT(500),
        LONG(10_000);

        private final int maxCharacters;

        Length(int maxCharacters) {
            this.maxCharacters = maxCharacters;
        }

        public int maxCharacters() {
            return maxCharacters;
        }
    }

    public Text {
        id = SurveyRules.requireText(id, "Question id");
        text = SurveyRules.requireText(text, "Question text");
        length = length == null ? Length.SHORT : length;
    }

    @Override
    public void checkAnswer(SurveyAnswer answer) {
        if (!(answer instanceof TextAnswer textAnswer)) {
            throw SurveyQuestion.wrongKind(this, answer);
        }
        if (textAnswer.text() != null && textAnswer.text().length() > length.maxCharacters()) {
            throw new SurveyValidationException(
                    "Answer to question " + id + " exceeds " + length.maxCharacters() + " characters");
        }
    }
}
