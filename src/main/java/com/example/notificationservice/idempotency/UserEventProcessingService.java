package com.example.notificationservice.idempotency;

import com.example.notificationservice.email.EmailService;
import com.example.notificationservice.event.UserEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserEventProcessingService implements UserEventProcessor {

    private static final Logger log =
            LoggerFactory.getLogger(UserEventProcessingService.class);

    private static final String DUPLICATE_EVENT_MESSAGE =
            "Повторное событие пропущено. Event ID: {}";

    private static final String CREATED_EVENT_MESSAGE =
            "Обработка события CREATED. Email: {}";

    private static final String DELETED_EVENT_MESSAGE =
            "Обработка события DELETED. Email: {}";

    private static final String CREATED_EMAIL_SUBJECT =
            "Аккаунт успешно создан";

    private static final String CREATED_EMAIL_TEXT =
            "Здравствуйте! Ваш аккаунт на сайте ваш сайт был успешно создан.";

    private static final String DELETED_EMAIL_SUBJECT =
            "Аккаунт удалён";

    private static final String DELETED_EMAIL_TEXT =
            "Здравствуйте! Ваш аккаунт был удалён.";

    private final ProcessedEventRepository processedEventRepository;
    private final EmailService emailService;

    public UserEventProcessingService(
            ProcessedEventRepository processedEventRepository,
            EmailService emailService
    ) {
        this.processedEventRepository = processedEventRepository;
        this.emailService = emailService;
    }

    @Override
    @Transactional
    public void process(UserEvent event) {
        int inserted = processedEventRepository.insertIfAbsent(event.eventId());

        if (inserted == 0) {
            log.info(DUPLICATE_EVENT_MESSAGE, event.eventId());
            return;
        }

        switch (event.operation()) {
            case CREATED -> {
                log.info(CREATED_EVENT_MESSAGE, event.email());

                emailService.sendEmail(
                        event.email(),
                        CREATED_EMAIL_SUBJECT,
                        CREATED_EMAIL_TEXT
                );
            }

            case DELETED -> {
                log.info(DELETED_EVENT_MESSAGE, event.email());

                emailService.sendEmail(
                        event.email(),
                        DELETED_EMAIL_SUBJECT,
                        DELETED_EMAIL_TEXT
                );
            }
        }
    }
}
