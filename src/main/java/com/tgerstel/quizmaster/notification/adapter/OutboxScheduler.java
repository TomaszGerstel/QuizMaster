package com.tgerstel.quizmaster.notification.adapter;

import com.tgerstel.quizmaster.notification.application.OutboxProcessor;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Runs the outbox processor periodically. Intervals: {@code quizmaster.outbox.poll-interval} (default 5 s) and
 * {@code quizmaster.outbox.recovery-interval} (default 1 min).
 */
class OutboxScheduler {

    private final OutboxProcessor processor;

    OutboxScheduler(OutboxProcessor processor) {
        this.processor = processor;
    }

    @Scheduled(fixedDelayString = "${quizmaster.outbox.poll-interval:PT5S}")
    void deliver() {
        processor.processBatch();
    }

    @Scheduled(fixedDelayString = "${quizmaster.outbox.recovery-interval:PT1M}")
    void recover() {
        processor.recoverStuck();
    }
}
