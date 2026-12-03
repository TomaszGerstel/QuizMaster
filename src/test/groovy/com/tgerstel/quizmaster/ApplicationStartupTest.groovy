package com.tgerstel.quizmaster

import com.tgerstel.quizmaster.notification.application.EventPublisher
import com.tgerstel.quizmaster.notification.application.OutboxProcessor
import org.springframework.boot.builder.SpringApplicationBuilder
import org.springframework.context.ConfigurableApplicationContext
import org.springframework.data.mongodb.MongoTransactionManager
import org.testcontainers.containers.MongoDBContainer
import spock.lang.AutoCleanup
import spock.lang.Shared
import spock.lang.Specification
import spock.lang.Tag

/**
 * Starts the whole application (legacy model and new modules together) against a MongoDB replica set, with the
 * same profile as local development. Catches wiring problems the sliced tests cannot see, such as two beans with
 * the same name (legacy and outbox EventHandlerRegistry).
 */
@Tag('docker')
class ApplicationStartupTest extends Specification {

    @Shared
    @AutoCleanup('stop')
    MongoDBContainer mongo = new MongoDBContainer('mongo:8.2')

    @Shared
    @AutoCleanup
    ConfigurableApplicationContext context

    def setupSpec() {
        mongo.start()
        // Command-line arguments, not builder properties: those are only defaults, and application-dev.yml would
        // override them with the local Mongo on localhost:27017.
        context = new SpringApplicationBuilder(QuizMasterApplication)
                .profiles('dev')
                .run(
                        "--spring.data.mongodb.uri=${mongo.getReplicaSetUrl('quizmaster')}".toString(),
                        '--spring.liquibase.enabled=false',
                        '--server.port=0')
    }

    def "the application context starts with the legacy model and the new outbox side by side"() {
        expect:
        context.isActive()
        context.getBean(MongoTransactionManager) != null
        context.getBean(EventPublisher) != null
        context.getBean(com.tgerstel.quizmaster.notification.application.EventHandlerRegistry) != null
        context.getBean(com.tgerstel.quizmaster.adapter.event.EventHandlerRegistry) != null
    }

    def "the outbox processor runs against the database"() {
        expect:
        context.getBean(OutboxProcessor).processBatch() == 0
    }
}
