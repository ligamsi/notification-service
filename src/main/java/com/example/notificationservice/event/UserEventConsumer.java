package com.example.notificationservice.event;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class UserEventConsumer {

    @KafkaListener(topics = "user-events")
    public void consume(UserEvent event) {
        System.out.println("Получено событие:");
        System.out.println("Email: " + event.email());
        System.out.println("Operation: " + event.operation());
    }
}