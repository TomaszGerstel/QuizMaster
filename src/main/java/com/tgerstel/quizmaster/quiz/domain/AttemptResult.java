package com.tgerstel.quizmaster.quiz.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * The final result of an Attempt.
 *
 * @param percentage {@code score / maxScore × 100}, two decimal places, always within 0–100
 * @param passed     {@code null} when the Quiz has no Pass Threshold
 */
public record AttemptResult(BigDecimal score, BigDecimal maxScore, BigDecimal percentage, Boolean passed) {

    static AttemptResult of(BigDecimal score, BigDecimal maxScore, Integer passThreshold) {
        var percentage = maxScore.signum() == 0
                ? DomainRules.zeroPoints()
                : score.multiply(BigDecimal.valueOf(100)).divide(maxScore, DomainRules.POINTS_SCALE, RoundingMode.HALF_UP);
        Boolean passed = passThreshold == null ? null : percentage.compareTo(BigDecimal.valueOf(passThreshold)) >= 0;
        return new AttemptResult(score, maxScore, percentage, passed);
    }
}
