package com.tgerstel.quizmaster.infrastructure

import com.mongodb.MongoCommandException
import com.mongodb.client.MongoClient
import com.mongodb.client.MongoClients
import org.bson.Document
import org.springframework.context.annotation.AnnotationConfigApplicationContext
import org.springframework.context.annotation.Bean
import org.springframework.data.mongodb.MongoDatabaseFactory
import org.springframework.data.mongodb.MongoTransactionManager
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.SimpleMongoClientDatabaseFactory
import org.springframework.transaction.annotation.EnableTransactionManagement
import org.springframework.transaction.annotation.Transactional
import org.testcontainers.containers.GenericContainer
import org.testcontainers.containers.wait.strategy.Wait
import org.testcontainers.images.builder.ImageFromDockerfile
import spock.lang.Shared
import spock.lang.Specification
import spock.lang.Tag

import java.nio.file.Paths
import java.time.Duration
import java.util.function.Supplier

/**
 * Ticket 01 / ADR-0007: the MongoDB image from docker/mongo runs as a single-node replica set with keyfile
 * authentication, initiates itself idempotently through its healthcheck, and supports multi-document transactions.
 *
 * <p>Tagged {@code docker}: needs a Docker Engine (Testcontainers). Runs with {@code ./gradlew test} locally and in
 * CI; excluded only from the backend image build ({@code -PexcludeDockerTests}).
 */
@Tag('docker')
class MongoReplicaSetTest extends Specification {

    private static final String ROOT_USER = 'root'
    private static final String ROOT_PASS = 'replica-test-pass'
    private static final String DATABASE = 'quizmaster'
    private static final String HEALTHCHECK = '/usr/local/bin/mongo-replica-healthcheck.sh'

    @Shared
    GenericContainer mongo = new GenericContainer(
            new ImageFromDockerfile('quizmaster-mongo-replica-test').withFileFromPath('.', Paths.get('docker/mongo')))
            .withEnv('MONGO_INITDB_ROOT_USERNAME', ROOT_USER)
            .withEnv('MONGO_INITDB_ROOT_PASSWORD', ROOT_PASS)
            .withExposedPorts(27017)
            .waitingFor(Wait.forHealthcheck().withStartupTimeout(Duration.ofMinutes(3)))

    @Shared
    MongoClient client

    @Shared
    AnnotationConfigApplicationContext context

    def setupSpec() {
        mongo.start()
        // Same connection options as the dev profile: root credentials and a direct connection.
        client = MongoClients.create(uri("${ROOT_USER}:${ROOT_PASS}@"))

        context = new AnnotationConfigApplicationContext()
        context.registerBean(MongoDatabaseFactory,
                { -> new SimpleMongoClientDatabaseFactory(client, DATABASE) } as Supplier<MongoDatabaseFactory>)
        context.register(TransactionConfig)
        context.refresh()
    }

    def cleanupSpec() {
        context?.close()
        client?.close()
        mongo?.stop()
    }

    def "the container is a healthy single-node replica set whose member is PRIMARY"() {
        when:
        def status = admin().runCommand(new Document('replSetGetStatus', 1))

        then:
        status.getString('set') == 'rs0'
        def members = status.getList('members', Document)
        members.size() == 1
        members[0].getString('stateStr') == 'PRIMARY'
    }

    def "authentication is enforced"() {
        given:
        def anonymous = MongoClients.create(uri(''))

        when:
        anonymous.getDatabase(DATABASE).getCollection('any').countDocuments()

        then:
        def e = thrown(MongoCommandException)
        e.errorCode == 13 // Unauthorized

        cleanup:
        anonymous.close()
    }

    def "running the initialising healthcheck again is idempotent"() {
        given:
        def configVersionBefore = replicaSetConfigVersion()

        when:
        def first = mongo.execInContainer(HEALTHCHECK)
        def second = mongo.execInContainer(HEALTHCHECK)

        then:
        first.exitCode == 0
        second.exitCode == 0
        replicaSetConfigVersion() == configVersionBefore
    }

    def "a @Transactional write to two collections is committed together"() {
        when:
        writer().write('committed', false)

        then:
        count('tx_quiz', 'committed') == 1
        count('tx_attempt', 'committed') == 1
    }

    def "a @Transactional write to two collections is rolled back together"() {
        when:
        writer().write('rolled-back', true)

        then:
        thrown(IllegalStateException)
        count('tx_quiz', 'rolled-back') == 0
        count('tx_attempt', 'rolled-back') == 0
    }

    private String uri(String credentials) {
        "mongodb://${credentials}${mongo.host}:${mongo.getMappedPort(27017)}/${DATABASE}?authSource=admin&directConnection=true"
    }

    private admin() {
        client.getDatabase('admin')
    }

    private int replicaSetConfigVersion() {
        admin().runCommand(new Document('replSetGetConfig', 1)).get('config', Document).getInteger('version')
    }

    private long count(String collection, String id) {
        client.getDatabase(DATABASE).getCollection(collection).countDocuments(new Document('_id', id))
    }

    private TwoCollectionWriter writer() {
        context.getBean(TwoCollectionWriter)
    }

    /**
     * Registered explicitly in setupSpec. Deliberately not annotated with @Configuration: the application's
     * component scan covers test classes too and would pick it up in other Spring Boot tests.
     */
    @EnableTransactionManagement
    static class TransactionConfig {

        @Bean
        MongoTemplate mongoTemplate(MongoDatabaseFactory factory) {
            new MongoTemplate(factory)
        }

        @Bean
        MongoTransactionManager transactionManager(MongoDatabaseFactory factory) {
            new MongoTransactionManager(factory)
        }

        @Bean
        TwoCollectionWriter twoCollectionWriter(MongoTemplate template) {
            new TwoCollectionWriter(template)
        }
    }

    static class TwoCollectionWriter {

        private final MongoTemplate template

        TwoCollectionWriter(MongoTemplate template) {
            this.template = template
        }

        @Transactional
        void write(String id, boolean failAfterWrites) {
            template.insert(new Document('_id', id), 'tx_quiz')
            template.insert(new Document('_id', id), 'tx_attempt')
            if (failAfterWrites) {
                throw new IllegalStateException('failure after both writes')
            }
        }
    }
}
