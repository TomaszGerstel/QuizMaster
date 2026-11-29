package com.tgerstel.quizmaster.notification.adapter;

import com.tgerstel.quizmaster.notification.application.OutboxRepository;
import com.tgerstel.quizmaster.notification.domain.OutboxEvent;
import com.tgerstel.quizmaster.notification.domain.OutboxStatus;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static com.tgerstel.quizmaster.notification.adapter.OutboxEventDocument.COLLECTION;

/**
 * Outbox storage on MongoDB. Inserts join a Spring-managed transaction; claims use a single atomic
 * {@code findAndModify}, so concurrent processors never take the same event.
 */
class MongoOutboxRepository implements OutboxRepository {

    private final MongoTemplate template;

    MongoOutboxRepository(MongoTemplate template) {
        this.template = template;
    }

    @Override
    public void insert(OutboxEvent event) {
        template.insert(OutboxEventDocument.from(event), COLLECTION);
    }

    @Override
    public Optional<OutboxEvent> claimNext(Instant now) {
        var due = Query.query(Criteria.where("status").is(OutboxStatus.PENDING).and("nextAttemptAt").lte(now))
                .with(Sort.by(Sort.Direction.ASC, "nextAttemptAt", "createdAt"));
        var claim = new Update()
                .set("status", OutboxStatus.PROCESSING)
                .set("claimedAt", now)
                .set("claimId", UUID.randomUUID().toString())
                .inc("attempts", 1);
        var claimed = template.findAndModify(due, claim, FindAndModifyOptions.options().returnNew(true),
                OutboxEventDocument.class, COLLECTION);
        return Optional.ofNullable(claimed).map(OutboxEventDocument::toDomain);
    }

    @Override
    public boolean saveOutcome(OutboxEvent event) {
        var heldBySameClaim = Query.query(Criteria.where("_id").is(event.id().toString())
                .and("status").is(OutboxStatus.PROCESSING)
                .and("claimId").is(event.claimId()));
        var outcome = new Update()
                .set("status", event.status())
                .set("nextAttemptAt", event.nextAttemptAt())
                .set("processedAt", event.processedAt())
                .set("lastError", event.lastError());
        return template.updateFirst(heldBySameClaim, outcome, COLLECTION).getModifiedCount() == 1;
    }

    @Override
    public int releaseStuck(Instant claimedBefore) {
        var stuck = Query.query(Criteria.where("status").is(OutboxStatus.PROCESSING).and("claimedAt").lt(claimedBefore));
        var release = new Update().set("status", OutboxStatus.PENDING).unset("claimId");
        return (int) template.updateMulti(stuck, release, COLLECTION).getModifiedCount();
    }

    @Override
    public Optional<OutboxEvent> findById(UUID id) {
        return Optional.ofNullable(template.findById(id.toString(), OutboxEventDocument.class, COLLECTION))
                .map(OutboxEventDocument::toDomain);
    }
}
