package com.tgerstel.quizmaster.quiz.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.HashSet;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * Small validation and arithmetic helpers shared inside the quiz domain.
 */
final class DomainRules {

    /** Points, Weights and percentages are kept with two decimal places. */
    static final int POINTS_SCALE = 2;

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private DomainRules() {
    }

    static String requireText(String value, String what) {
        if (value == null || value.isBlank()) {
            throw new QuizValidationException(what + " must not be blank");
        }
        return value.strip();
    }

    static String optionalText(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    static String requireEmail(String value, String what) {
        var email = requireText(value, what).toLowerCase();
        if (!EMAIL.matcher(email).matches()) {
            throw new QuizValidationException(what + " is not a valid email address");
        }
        return email;
    }

    /** A Weight defaults to 1, must be positive and have at most two decimal places. */
    static BigDecimal requireWeight(BigDecimal weight, String questionId) {
        var value = weight == null ? BigDecimal.ONE : weight;
        if (value.signum() <= 0) {
            throw new QuizValidationException("Weight of question " + questionId + " must be greater than 0");
        }
        if (value.stripTrailingZeros().scale() > POINTS_SCALE) {
            throw new QuizValidationException(
                    "Weight of question " + questionId + " must have at most " + POINTS_SCALE + " decimal places");
        }
        return value.setScale(POINTS_SCALE, RoundingMode.UNNECESSARY);
    }

    static BigDecimal points(BigDecimal value) {
        return value.setScale(POINTS_SCALE, RoundingMode.HALF_UP);
    }

    static BigDecimal zeroPoints() {
        return BigDecimal.ZERO.setScale(POINTS_SCALE, RoundingMode.UNNECESSARY);
    }

    static <T> void requireUniqueIds(Collection<T> items, Function<T, String> id, String what) {
        var seen = new HashSet<String>();
        for (T item : items) {
            if (!seen.add(id.apply(item))) {
                throw new QuizValidationException("Duplicate " + what + " id: " + id.apply(item));
            }
        }
    }
}
