package com.example.notificationservice.config;

import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.util.backoff.BackOffExecution;
import org.springframework.util.backoff.FixedBackOff;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.TopicPartition;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

class KafkaRetryConfigTest {

    @Test
    void shouldCreateKafkaErrorHandler() {
        KafkaRetryConfig config = new KafkaRetryConfig();

        FixedBackOff backOff = config.kafkaRetryBackOff();

        @SuppressWarnings("unchecked")
        KafkaTemplate<Object, Object> kafkaTemplate =
                (KafkaTemplate<Object, Object>) mock(KafkaTemplate.class);

        assertNotNull(config.kafkaErrorHandler(
                backOff,
                kafkaTemplate,
                config.dltDestinationResolver()
        ));
    }

    @Test
    void shouldRetryThreeTimesWithTwoSecondInterval() {
        KafkaRetryConfig config = new KafkaRetryConfig();

        FixedBackOff backOff = config.kafkaRetryBackOff();
        BackOffExecution execution = backOff.start();

        assertEquals(2000L, execution.nextBackOff());
        assertEquals(2000L, execution.nextBackOff());
        assertEquals(2000L, execution.nextBackOff());
        assertEquals(BackOffExecution.STOP, execution.nextBackOff());
    }

    @Test
    void shouldRouteFailedMessageToDeadLetterTopic() {
        KafkaRetryConfig config = new KafkaRetryConfig();

        ConsumerRecord<String, String> record =
                new ConsumerRecord<>("user-events", 0, 0L, "key", "value");

        TopicPartition destination =
                config.dltDestinationResolver().apply(
                        record,
                        new RuntimeException("Processing failed")
                );

        assertEquals("user-events-dlt", destination.topic());
        assertEquals(-1, destination.partition());
    }
}
