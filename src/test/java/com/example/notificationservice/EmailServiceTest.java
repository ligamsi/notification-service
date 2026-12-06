package com.example.notificationservice;

import com.example.notificationservice.email.EmailService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class EmailServiceTest {

    @Test
    void shouldSendEmail() {
        JavaMailSender mailSender = mock(JavaMailSender.class);

        EmailService emailService = new EmailService(
                mailSender,
                "sender@mail.ru"
        );

        emailService.sendEmail(
                "recipient@mail.ru",
                "Test subject",
                "Test message"
        );

        ArgumentCaptor<SimpleMailMessage> captor =
                ArgumentCaptor.forClass(SimpleMailMessage.class);

        verify(mailSender).send(captor.capture());

        SimpleMailMessage message = captor.getValue();

        assertEquals("sender@mail.ru", message.getFrom());
        assertEquals("recipient@mail.ru", message.getTo()[0]);
        assertEquals("Test subject", message.getSubject());
        assertEquals("Test message", message.getText());
    }

    @Test
    void shouldThrowExceptionWhenEmailSendingFails() {
        JavaMailSender mailSender = mock(JavaMailSender.class);

        doThrow(new RuntimeException("SMTP error"))
                .when(mailSender)
                .send(any(SimpleMailMessage.class));

        EmailService emailService = new EmailService(
                mailSender,
                "sender@mail.ru"
        );

        assertThrows(
                RuntimeException.class,
                () -> emailService.sendEmail(
                        "recipient@mail.ru",
                        "Test subject",
                        "Test message"
                )
        );
    }
}
