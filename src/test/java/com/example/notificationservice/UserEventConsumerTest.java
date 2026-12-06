package com.example.notificationservice;

import com.example.notificationservice.event.UserEvent;
import com.example.notificationservice.event.UserEventConsumer;
import com.example.notificationservice.idempotency.UserEventProcessingService;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.mockito.Mockito.*;

class UserEventConsumerTest {

    @Test
    void shouldProcessEventWhenUserCreated() {
        UserEventProcessingService processingService =
                mock(UserEventProcessingService.class);

        UserEventConsumer consumer =
                new UserEventConsumer(processingService);

        UserEvent event = new UserEvent(
                UUID.randomUUID(),
                "test@mail.ru",
                UserEvent.Operation.CREATED
        );

        consumer.consume(event);

        verify(processingService).process(event);
    }

    @Test
    void shouldProcessEventWhenUserDeleted() {
        UserEventProcessingService processingService =
                mock(UserEventProcessingService.class);

        UserEventConsumer consumer =
                new UserEventConsumer(processingService);

        UserEvent event = new UserEvent(
                UUID.randomUUID(),
                "test@mail.ru",
                UserEvent.Operation.DELETED
        );

        consumer.consume(event);

        verify(processingService).process(event);
    }

    @Test
    void shouldNotProcessEventWhenEmailIsNull() {
        UserEventProcessingService processingService =
                mock(UserEventProcessingService.class);

        UserEventConsumer consumer =
                new UserEventConsumer(processingService);

        UserEvent event = new UserEvent(
                UUID.randomUUID(),
                null,
                UserEvent.Operation.DELETED
        );

        consumer.consume(event);

        verifyNoInteractions(processingService);
    }

    @Test
    void shouldNotProcessEventWhenOperationIsNull() {
        UserEventProcessingService processingService =
                mock(UserEventProcessingService.class);

        UserEventConsumer consumer =
                new UserEventConsumer(processingService);

        UserEvent event = new UserEvent(
                UUID.randomUUID(),
                "test@mail.ru",
                null
        );

        consumer.consume(event);

        verifyNoInteractions(processingService);
    }

    @Test
    void shouldNotProcessEventWhenEventIdIsNull() {
        UserEventProcessingService processingService =
                mock(UserEventProcessingService.class);

        UserEventConsumer consumer =
                new UserEventConsumer(processingService);

        UserEvent event = new UserEvent(
                null,
                "test@mail.ru",
                UserEvent.Operation.CREATED
        );

        consumer.consume(event);

        verifyNoInteractions(processingService);
    }

    @Test
    void shouldNotProcessNullEvent() {
        UserEventProcessingService processingService =
                mock(UserEventProcessingService.class);

        UserEventConsumer consumer =
                new UserEventConsumer(processingService);

        consumer.consume(null);

        verifyNoInteractions(processingService);
    }
}
