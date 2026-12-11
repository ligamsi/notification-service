package com.example.notificationservice.idempotency;

import com.example.notificationservice.event.UserEvent;

public interface UserEventProcessor {

    void process(UserEvent event);
}