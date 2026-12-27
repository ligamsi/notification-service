package com.example.notificationservice.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import org.springframework.kafka.annotation.KafkaListener;
import com.example.notificationservice.event.UserEvent;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
@SpringBootTest(properties = {
        "MAIL_USERNAME=test@mail.ru",
        "MAIL_PASSWORD=test-password"
})
@DirtiesContext
@Import(KafkaRetryIntegrationTest.TestConfig.class)
class KafkaRetryIntegrationTest {
    @Container
    static final KafkaContainer kafka =
            new KafkaContainer(DockerImageName.parse("apache/kafka:4.1.1"));

    @Container
    static final PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("notification_service_test")
                    .withUsername("test")
                    .withPassword("test");

    @Autowired
    private KafkaTemplate<Object, Object> kafkaTemplate;

    private static final CountDownLatch dltLatch = new CountDownLatch(1);
    private static final AtomicReference<UserEvent> dltEvent =
            new AtomicReference<>();

    @DynamicPropertySource
    static void kafkaProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @BeforeEach
    void resetAttempts() {
        FailingListener.attempts.set(0);
    }

    @Test
    void shouldRetryThreeTimesAndSendMessageToDlt() throws Exception {
        UserEvent event = new UserEvent(
                UUID.randomUUID(),
                "test@mail.ru",
                UserEvent.Operation.CREATED
        );

        kafkaTemplate.send("retry-test", event)
                .get(10, TimeUnit.SECONDS);

        boolean received = dltLatch.await(15, TimeUnit.SECONDS);

        assertTrue(received, "Сообщение не попало в DLT");

        assertEquals(4, FailingListener.attempts.get());

        assertEquals(event, dltEvent.get());
    }

    @TestConfiguration
    static class TestConfig {

        @Bean
        FailingListener failingListener() {
            return new FailingListener();
        }

        @Bean
        NewTopic retryTestTopic() {
            return new NewTopic("retry-test", 1, (short) 1);
        }

        @Bean
        DltListener dltListener() {
            return new DltListener();
        }
    }

    static class FailingListener {
        static final AtomicInteger attempts = new AtomicInteger();

        @KafkaListener(topics = "retry-test")
        public void consume(UserEvent event) {
            attempts.incrementAndGet();
            throw new RuntimeException("Test processing failure");
        }
    }

    static class DltListener {

        @KafkaListener(topics = "user-events-dlt")
        public void consume(UserEvent event) {
            dltEvent.set(event);
            dltLatch.countDown();
        }
    }
}