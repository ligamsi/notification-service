package com.example.notificationservice.event;

import java.util.UUID;

public record UserEvent(
        UUID eventId,
        String email,
        Operation operation
) {
    public enum Operation {
        CREATED,
        DELETED
    }
}