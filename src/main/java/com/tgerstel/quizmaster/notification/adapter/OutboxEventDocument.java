package com.tgerstel.quizmaster.notification.adapter;

import com.tgerstel.quizmaster.notification.domain.OutboxEvent;
import com.tgerstel.quizmaster.notification.domain.OutboxStatus;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.UUID;

/**
 * Stored form of an {@link OutboxEvent}. The id is kept as a string, independent of the driver's UUID representation.
 * The collection is separate from the legacy {@code domain_events} (ticket 03, option A).
 */
@Document(collection = OutboxEventDocument.COLLECTION)
record OutboxEventDocument(
        @Id String id,
        String type,
        String payload,
        OutboxStatus status,
        int attempts,
        Instant createdAt,
        Instant nextAttemptAt,
        Instant claimedAt,
        String claimId,
        Instant processedAt,
        String lastError
) {

    static final String COLLECTION = "outbox_events";

    static OutboxEventDocument from(OutboxEvent e) {
        return new OutboxEventDocument(e.id().toString(), e.type(), e.payload(), e.status(), e.attempts(),
                e.createdAt(), e.nextAttemptAt(), e.claimedAt(), e.claimId(), e.processedAt(), e.lastError());
    }

    OutboxEvent toDomain() {
        return new OutboxEvent(UUID.fromString(id), type, payload, status, attempts, createdAt, nextAttemptAt,
                claimedAt, claimId, processedAt, lastError);
    }
}
