package com.example.notificationservice.idempotency;

import com.example.notificationservice.email.EmailService;
import com.example.notificationservice.event.UserEvent;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.mockito.Mockito.*;

class UserEventProcessingServiceTest {

    @Test
    void shouldSendEmailWhenEventIsNew() {
        ProcessedEventRepository repository =
                mock(ProcessedEventRepository.class);
        EmailService emailService = mock(EmailService.class);

        UserEventProcessingService service =
                new UserEventProcessingService(repository, emailService);

        UUID eventId = UUID.randomUUID();

        UserEvent event = new UserEvent(
                eventId,
                "test@mail.ru",
                UserEvent.Operation.CREATED
        );

        when(repository.insertIfAbsent(eventId)).thenReturn(1);

        service.process(event);

        verify(emailService).sendEmail(
                "test@mail.ru",
                "Аккаунт успешно создан",
                "Здравствуйте! Ваш аккаунт на сайте ваш сайт был успешно создан."
        );
    }

    @Test
    void shouldNotSendEmailWhenEventWasAlreadyProcessed() {
        ProcessedEventRepository repository =
                mock(ProcessedEventRepository.class);
        EmailService emailService = mock(EmailService.class);

        UserEventProcessingService service =
                new UserEventProcessingService(repository, emailService);

        UUID eventId = UUID.randomUUID();

        UserEvent event = new UserEvent(
                eventId,
                "test@mail.ru",
                UserEvent.Operation.CREATED
        );

        when(repository.insertIfAbsent(eventId)).thenReturn(0);

        service.process(event);

        verifyNoInteractions(emailService);
    }

    @Test
    void shouldSendDeletionEmailWhenEventIsNew() {
        ProcessedEventRepository repository =
                mock(ProcessedEventRepository.class);
        EmailService emailService = mock(EmailService.class);

        UserEventProcessingService service =
                new UserEventProcessingService(repository, emailService);

        UUID eventId = UUID.randomUUID();

        UserEvent event = new UserEvent(
                eventId,
                "test@mail.ru",
                UserEvent.Operation.DELETED
        );

        when(repository.insertIfAbsent(eventId)).thenReturn(1);

        service.process(event);

        verify(emailService).sendEmail(
                "test@mail.ru",
                "Аккаунт удалён",
                "Здравствуйте! Ваш аккаунт был удалён."
        );
    }


    @Test
    void shouldPropagateExceptionWhenEmailSendingFails() {
        ProcessedEventRepository repository =
                mock(ProcessedEventRepository.class);
        EmailService emailService = mock(EmailService.class);

        UserEventProcessingService service =
                new UserEventProcessingService(repository, emailService);

        UUID eventId = UUID.randomUUID();

        UserEvent event = new UserEvent(
                eventId,
                "test@mail.ru",
                UserEvent.Operation.CREATED
        );

        when(repository.insertIfAbsent(eventId)).thenReturn(1);

        doThrow(new RuntimeException("SMTP error"))
                .when(emailService)
                .sendEmail(anyString(), anyString(), anyString());

        org.junit.jupiter.api.Assertions.assertThrows(
                RuntimeException.class,
                () -> service.process(event)
        );
    }
}
