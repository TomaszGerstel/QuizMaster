package com.tgerstel.quizmaster.survey.domain;

import java.util.Collection;
import java.util.HashSet;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * Validation helpers of the survey domain. Deliberately not shared with the quiz module (ADR-0001).
 */
final class SurveyRules {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private SurveyRules() {
    }

    static String requireText(String value, String what) {
        if (value == null || value.isBlank()) {
            throw new SurveyValidationException(what + " must not be blank");
        }
        return value.strip();
    }

    static String optionalText(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    static String requireEmail(String value, String what) {
        var email = requireText(value, what).toLowerCase();
        if (!EMAIL.matcher(email).matches()) {
            throw new SurveyValidationException(what + " is not a valid email address");
        }
        return email;
    }

    static <T> void requireUniqueIds(Collection<T> items, Function<T, String> id, String what) {
        var seen = new HashSet<String>();
        for (T item : items) {
            if (!seen.add(id.apply(item))) {
                throw new SurveyValidationException("Duplicate " + what + " id: " + id.apply(item));
            }
        }
    }
}
