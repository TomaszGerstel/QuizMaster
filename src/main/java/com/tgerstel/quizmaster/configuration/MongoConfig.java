package com.tgerstel.quizmaster.configuration;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.MongoTransactionManager;
import org.springframework.data.mongodb.config.EnableMongoAuditing;

@Configuration
@ConditionalOnProperty(name = "mongo.enabled", havingValue = "true", matchIfMissing = true)
@EnableMongoAuditing
public class MongoConfig {

    /**
     * Enables {@code @Transactional} for MongoDB (ADR-0007). Requires the replica set from {@code docker/mongo}.
     * Code without {@code @Transactional} (the legacy model) is unaffected.
     */
    @Bean
    MongoTransactionManager transactionManager(MongoDatabaseFactory databaseFactory) {
        return new MongoTransactionManager(databaseFactory);
    }
}
