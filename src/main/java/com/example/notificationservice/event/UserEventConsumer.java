package com.example.notificationservice.event;

import com.example.notificationservice.idempotency.UserEventProcessingService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
public class UserEventConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(UserEventConsumer.class);

    private final UserEventProcessingService processingService;

    public UserEventConsumer(UserEventProcessingService processingService) {
        this.processingService = processingService;
    }

    @KafkaListener(topics = "user-events")
    public void consume(UserEvent event) {

        if (event == null) {
            log.warn("Получено пустое событие");
            return;
        }

        if (event.eventId() == null) {
            log.warn("Получено событие без eventId");
            return;
        }

        if (event.email() == null || event.email().isBlank()) {
            log.warn("Получено событие с пустым email. Event ID: {}", event.eventId());
            return;
        }

        if (event.operation() == null) {
            log.warn("Получено событие с пустой операцией. Email: {}", event.email());
            return;
        }

        processingService.process(event);
    }
}
