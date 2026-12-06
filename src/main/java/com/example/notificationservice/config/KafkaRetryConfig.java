package com.example.notificationservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.util.backoff.FixedBackOff;

import java.util.function.BiFunction;

@Configuration
public class KafkaRetryConfig {

    @Bean
    public FixedBackOff kafkaRetryBackOff() {
        return new FixedBackOff(2000L, 3L);
    }

    @Bean
    public BiFunction<ConsumerRecord<?, ?>, Exception, TopicPartition>
    dltDestinationResolver() {
        return (record, exception) ->
                new TopicPartition("user-events-dlt", -1);
    }

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(
            FixedBackOff kafkaRetryBackOff,
            KafkaTemplate<Object, Object> kafkaTemplate,
            BiFunction<ConsumerRecord<?, ?>, Exception, TopicPartition> dltDestinationResolver
    ) {
        DeadLetterPublishingRecoverer recoverer =
                new DeadLetterPublishingRecoverer(
                        kafkaTemplate,
                        dltDestinationResolver
                );

        recoverer.setFailIfSendResultIsError(true);

        return new DefaultErrorHandler(recoverer, kafkaRetryBackOff);
    }

    @Bean
    public NewTopic userEventsDltTopic() {
        return new NewTopic("user-events-dlt", 1, (short) 1);
    }
}
