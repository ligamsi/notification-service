package com.example.notificationservice.event;

public record UserEvent(
        String email,
        Operation operation
) {
    public enum Operation {
        CREATED,
        DELETED
    }
}