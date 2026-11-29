package com.tgerstel.quizmaster.quiz.domain;

/**
 * One option of a choice Question. {@code correct} is part of the Answer Key.
 */
public record ChoiceOption(String id, String text, boolean correct) {

    public ChoiceOption {
        id = DomainRules.requireText(id, "Option id");
        text = DomainRules.requireText(text, "Option text");
    }
}
