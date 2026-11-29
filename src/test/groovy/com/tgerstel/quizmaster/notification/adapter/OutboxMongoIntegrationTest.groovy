package com.tgerstel.quizmaster.notification.adapter

import com.fasterxml.jackson.databind.ObjectMapper
import com.mongodb.client.MongoClient
import com.mongodb.client.MongoClients
import com.tgerstel.quizmaster.notification.application.EventHandler
import com.tgerstel.quizmaster.notification.application.EventPublisher
import com.tgerstel.quizmaster.notification.application.OutboxProcessor
import com.tgerstel.quizmaster.notification.application.OutboxRepository
import com.tgerstel.quizmaster.notification.domain.OutboxStatus
import org.bson.Document
import org.springframework.boot.convert.ApplicationConversionService
import org.springframework.context.annotation.AnnotationConfigApplicationContext
import org.springframework.context.annotation.Bean
import org.springframework.core.env.MapPropertySource
import org.springframework.data.mongodb.MongoDatabaseFactory
import org.springframework.data.mongodb.MongoTransactionManager
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.SimpleMongoClientDatabaseFactory
import org.springframework.transaction.IllegalTransactionStateException
import org.springframework.transaction.annotation.EnableTransactionManagement
import org.springframework.transaction.support.TransactionTemplate
import org.testcontainers.containers.MongoDBContainer
import spock.lang.Shared
import spock.lang.Specification
import spock.lang.Tag

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Ticket 03 / ADR-0007: the outbox wired by {@link NotificationConfiguration} on a real MongoDB replica set.
 * Tagged {@code docker} (Testcontainers); excluded only from the backend image build.
 */
@Tag('docker')
class OutboxMongoIntegrationTest extends Specification {

    static final String DATABASE = 'outbox_it'
    static final String STATE = 'tx_state'

    @Shared
    MongoDBContainer mongo = new MongoDBContainer('mongo:8.2')

    @Shared
    MongoClient client

    @Shared
    AnnotationConfigApplicationContext context

    @Shared
    TestClock clock = new TestClock()

    def setupSpec() {
        mongo.start()
        client = MongoClients.create(mongo.replicaSetUrl)

        context = new AnnotationConfigApplicationContext()
        context.beanFactory.conversionService = ApplicationConversionService.sharedInstance
        context.environment.propertySources.addFirst(new MapPropertySource('test', [
                'quizmaster.outbox.batch-size'   : '10',
                'quizmaster.outbox.stuck-timeout': 'PT1M']))
        context.registerBean(MongoClient, { -> client } as java.util.function.Supplier<MongoClient>)
        context.registerBean(Clock, { -> clock } as java.util.function.Supplier<Clock>)
        context.register(InfrastructureForTest, NotificationConfiguration)
        context.refresh()
    }

    def cleanupSpec() {
        context?.close()
        client?.close()
        mongo?.stop()
    }

    def setup() {
        clock.now = Instant.parse('2026-11-29T10:00:00Z')
        database().getCollection(OutboxEventDocument.COLLECTION).drop()
        database().getCollection(STATE).drop()
        // collections are created up front: creating them inside a multi-document transaction would also work on
        // MongoDB 8, but keeping DDL out of the tests' transactions makes failures easier to read
        database().createCollection(OutboxEventDocument.COLLECTION)
        database().createCollection(STATE)
        handlers().each { it.reset() }
    }

    def "the event is committed together with the state change"() {
        when:
        transactionally {
            template().insert(new Document('_id', 'quiz-1'), STATE)
            publisher().publish('test.recorded', new SamplePayload(text: 'created', number: 1))
        }

        then:
        stateCount() == 1
        outboxCount() == 1
    }

    def "an exception after the state change leaves neither the change nor the event"() {
        when:
        transactionally {
            template().insert(new Document('_id', 'quiz-1'), STATE)
            publisher().publish('test.recorded', new SamplePayload(text: 'created', number: 1))
            throw new IllegalStateException('failure after both writes')
        }

        then:
        thrown(IllegalStateException)
        stateCount() == 0
        outboxCount() == 0
    }

    def "publishing outside a transaction is rejected"() {
        when:
        publisher().publish('test.recorded', new SamplePayload(text: 'lonely', number: 0))

        then:
        thrown(IllegalTransactionStateException)
        outboxCount() == 0
    }

    def "a published event is delivered to its handler and completed"() {
        given:
        transactionally { publisher().publish('test.recorded', new SamplePayload(text: 'hello', number: 7)) }

        when:
        def count = processor().processBatch()

        then:
        count == 1
        def recorded = recordingHandler().received.values().toList()
        recorded.size() == 1
        recorded[0].text == 'hello'
        recorded[0].number == 7
        def stored = onlyEvent()
        stored.status() == OutboxStatus.COMPLETED
        stored.attempts() == 1
        stored.processedAt() == clock.now
    }

    def "concurrent processors never handle the same event"() {
        given:
        def events = 120
        transactionally { events.times { publisher().publish('test.recorded', new SamplePayload(text: "e$it", number: it)) } }
        def pool = Executors.newFixedThreadPool(6)
        def claimed = new AtomicInteger()

        when:
        6.times {
            pool.submit {
                int n
                while ((n = processor().processBatch()) > 0) {
                    claimed.addAndGet(n)
                }
            }
        }
        pool.shutdown()
        pool.awaitTermination(2, TimeUnit.MINUTES)

        then:
        claimed.get() == events
        recordingHandler().deliveries.get() == events
        recordingHandler().received.size() == events
        countByStatus(OutboxStatus.COMPLETED) == events
    }

    def "a handler failing on every attempt ends FAILED with the last error"() {
        given:
        transactionally { publisher().publish('test.failing', new SamplePayload(text: 'x', number: 1)) }

        when: 'the first attempt fails'
        processor().processBatch()

        then:
        with(onlyEvent()) {
            status() == OutboxStatus.PENDING
            attempts() == 1
            nextAttemptAt() == clock.now + Duration.ofSeconds(30)
            lastError() == 'IllegalStateException: smtp down'
        }
        processor().processBatch() == 0 // not due yet

        when: 'every backoff passes'
        [Duration.ofSeconds(30), Duration.ofSeconds(60), Duration.ofMinutes(5), Duration.ofMinutes(15)].each {
            clock.now = clock.now + it
            assert processor().processBatch() == 1
        }

        then:
        with(onlyEvent()) {
            status() == OutboxStatus.FAILED
            attempts() == 5
            lastError() == 'IllegalStateException: smtp down'
        }
        failingHandler().deliveries.get() == 5
    }

    def "a stuck claim is recovered after the timeout and the stale worker cannot complete it"() {
        given: 'a worker claims an event and hangs'
        transactionally { publisher().publish('test.recorded', new SamplePayload(text: 'stuck', number: 1)) }
        def stale = repository().claimNext(clock.now).get()

        expect: 'not recovered before the timeout'
        processor().recoverStuck() == 0
        onlyEvent().status() == OutboxStatus.PROCESSING

        when: 'the timeout passes and another run picks it up'
        clock.now = clock.now + Duration.ofMinutes(2)
        def released = processor().recoverStuck()
        processor().processBatch()

        then:
        released == 1
        recordingHandler().deliveries.get() == 1
        with(onlyEvent()) {
            status() == OutboxStatus.COMPLETED
            attempts() == 2
        }

        and: 'the hung worker finishing late is ignored'
        !repository().saveOutcome(stale.complete(clock.now))
    }

    // --- helpers -------------------------------------------------------------------------------------------------

    private void transactionally(Closure work) {
        new TransactionTemplate(context.getBean(MongoTransactionManager)).executeWithoutResult { work() }
    }

    private EventPublisher publisher() { context.getBean(EventPublisher) }

    private OutboxProcessor processor() { context.getBean(OutboxProcessor) }

    private OutboxRepository repository() { context.getBean(OutboxRepository) }

    private MongoTemplate template() { context.getBean(MongoTemplate) }

    private RecordingHandler recordingHandler() { context.getBean(RecordingHandler) }

    private FailingHandler failingHandler() { context.getBean(FailingHandler) }

    private List<ResettableHandler> handlers() { [recordingHandler(), failingHandler()] }

    private database() { client.getDatabase(DATABASE) }

    private long stateCount() { database().getCollection(STATE).countDocuments() }

    private long outboxCount() { database().getCollection(OutboxEventDocument.COLLECTION).countDocuments() }

    private long countByStatus(OutboxStatus status) {
        database().getCollection(OutboxEventDocument.COLLECTION).countDocuments(new Document('status', status.name()))
    }

    private onlyEvent() {
        def ids = database().getCollection(OutboxEventDocument.COLLECTION).find().collect { it.getString('_id') }
        assert ids.size() == 1
        repository().findById(UUID.fromString(ids[0])).get()
    }

    // --- test wiring (deliberately not @Configuration, so the application's component scan ignores it) ------------

    @EnableTransactionManagement
    static class InfrastructureForTest {

        @Bean
        MongoDatabaseFactory mongoDatabaseFactory(MongoClient client) {
            new SimpleMongoClientDatabaseFactory(client, DATABASE)
        }

        @Bean
        MongoTemplate mongoTemplate(MongoDatabaseFactory factory) {
            new MongoTemplate(factory)
        }

        @Bean
        MongoTransactionManager transactionManager(MongoDatabaseFactory factory) {
            new MongoTransactionManager(factory)
        }

        @Bean
        ObjectMapper objectMapper() {
            new ObjectMapper().findAndRegisterModules()
        }

        @Bean
        RecordingHandler recordingHandler() { new RecordingHandler() }

        @Bean
        FailingHandler failingHandler() { new FailingHandler() }
    }

    static class SamplePayload {
        String text
        int number
    }

    interface ResettableHandler {
        void reset()
    }

    static class RecordingHandler implements EventHandler<SamplePayload>, ResettableHandler {
        final Map<UUID, SamplePayload> received = new ConcurrentHashMap<>()
        final AtomicInteger deliveries = new AtomicInteger()

        String eventType() { 'test.recorded' }

        Class<SamplePayload> payloadType() { SamplePayload }

        void handle(UUID eventId, SamplePayload payload) {
            deliveries.incrementAndGet()
            received.put(eventId, payload)
        }

        void reset() {
            received.clear()
            deliveries.set(0)
        }
    }

    static class FailingHandler implements EventHandler<SamplePayload>, ResettableHandler {
        final AtomicInteger deliveries = new AtomicInteger()

        String eventType() { 'test.failing' }

        Class<SamplePayload> payloadType() { SamplePayload }

        void handle(UUID eventId, SamplePayload payload) {
            deliveries.incrementAndGet()
            throw new IllegalStateException('smtp down')
        }

        void reset() {
            deliveries.set(0)
        }
    }

    static class TestClock extends Clock {
        volatile Instant now = Instant.parse('2026-11-29T10:00:00Z')

        ZoneId getZone() { ZoneOffset.UTC }

        Clock withZone(ZoneId zone) { this }

        Instant instant() { now }
    }
}
