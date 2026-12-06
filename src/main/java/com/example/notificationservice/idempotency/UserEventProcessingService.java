package com.example.notificationservice.idempotency;

import com.example.notificationservice.email.EmailService;
import com.example.notificationservice.event.UserEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserEventProcessingService {

    private static final Logger log =
            LoggerFactory.getLogger(UserEventProcessingService.class);

    private final ProcessedEventRepository processedEventRepository;
    private final EmailService emailService;

    public UserEventProcessingService(
            ProcessedEventRepository processedEventRepository,
            EmailService emailService
    ) {
        this.processedEventRepository = processedEventRepository;
        this.emailService = emailService;
    }

    @Transactional
    public void process(UserEvent event) {
        int inserted = processedEventRepository.insertIfAbsent(event.eventId());

        if (inserted == 0) {
            log.info("Повторное событие пропущено. Event ID: {}", event.eventId());
            return;
        }

        switch (event.operation()) {
            case CREATED -> {
                log.info("Обработка события CREATED. Email: {}", event.email());

                emailService.sendEmail(
                        event.email(),
                        "Аккаунт успешно создан",
                        "Здравствуйте! Ваш аккаунт на сайте ваш сайт был успешно создан."
                );
            }

            case DELETED -> {
                log.info("Обработка события DELETED. Email: {}", event.email());

                emailService.sendEmail(
                        event.email(),
                        "Аккаунт удалён",
                        "Здравствуйте! Ваш аккаунт был удалён."
                );
            }
        }
    }
}
