package com.tgerstel.quizmaster.notification.adapter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tgerstel.quizmaster.notification.application.EventHandler;
import com.tgerstel.quizmaster.notification.application.EventHandlerRegistry;
import com.tgerstel.quizmaster.notification.application.EventPublisher;
import com.tgerstel.quizmaster.notification.application.OutboxEventPublisher;
import com.tgerstel.quizmaster.notification.application.OutboxProcessor;
import com.tgerstel.quizmaster.notification.application.OutboxRepository;
import com.tgerstel.quizmaster.notification.application.PayloadSerializer;
import com.tgerstel.quizmaster.notification.domain.RetryPolicy;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.time.Clock;
import java.time.Duration;

/**
 * Wires the transactional outbox (ADR-0007, ticket 03). Like the other Mongo-backed beans it is off when
 * {@code mongo.enabled=false} (the legacy in-memory test profile). Application classes are plain Java and get
 * their Spring behaviour (transactions, scheduling) only through the beans declared here.
 */
@Configuration
@ConditionalOnProperty(name = "mongo.enabled", havingValue = "true", matchIfMissing = true)
public class NotificationConfiguration {

    @Bean
    OutboxRepository outboxRepository(MongoTemplate mongoTemplate) {
        return new MongoOutboxRepository(mongoTemplate);
    }

    @Bean
    PayloadSerializer outboxPayloadSerializer(ObjectMapper objectMapper) {
        return new JacksonPayloadSerializer(objectMapper);
    }

    @Bean
    EventPublisher outboxEventPublisher(OutboxRepository repository, PayloadSerializer serializer,
                                  ObjectProvider<Clock> clock) {
        return new OutboxEventPublisher(repository, serializer, clock.getIfAvailable(Clock::systemUTC));
    }

    @Bean
    EventHandlerRegistry outboxEventHandlerRegistry(ObjectProvider<EventHandler<?>> handlers) {
        return new EventHandlerRegistry(handlers.orderedStream().toList());
    }

    @Bean
    OutboxProcessor outboxProcessor(OutboxRepository repository, EventHandlerRegistry registry,
                                    PayloadSerializer serializer, ObjectProvider<Clock> clock,
                                    @Value("${quizmaster.outbox.batch-size:50}") int batchSize,
                                    @Value("${quizmaster.outbox.stuck-timeout:PT5M}") Duration stuckTimeout) {
        return new OutboxProcessor(repository, registry, serializer, RetryPolicy.defaults(),
                clock.getIfAvailable(Clock::systemUTC), batchSize, stuckTimeout);
    }

    @Bean
    OutboxScheduler outboxScheduler(OutboxProcessor processor) {
        return new OutboxScheduler(processor);
    }
}
