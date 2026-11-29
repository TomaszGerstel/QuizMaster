package com.tgerstel.quizmaster.notification.domain;

public enum OutboxStatus {
    /** Waiting to be claimed once {@code nextAttemptAt} has passed. */
    PENDING,
    /** Claimed by a processor; returns to PENDING if the claim is older than the stuck timeout. */
    PROCESSING,
    /** Handled successfully; never delivered again. */
    COMPLETED,
    /** Gave up after the last allowed attempt. */
    FAILED
}
