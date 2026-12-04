package org.example.messaging;

import org.example.config.RabbitMQConfig;
import org.example.messaging.event.EmailEvent;
import org.example.messaging.event.NoteAuditEvent;
import org.example.messaging.event.ReminderEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class EventPublisherTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private EventPublisher eventPublisher;

    @Test
    void publishRegistrationEmail_sendsToEmailRoutingKey() {
        EmailEvent event = new EmailEvent("rohan@example.com", "Rohan", "USER_REGISTERED");

        eventPublisher.publishRegistrationEmail(event);

        verify(rabbitTemplate).convertAndSend(
                RabbitMQConfig.NOTES_EXCHANGE,
                RabbitMQConfig.ROUTING_KEY_USER_REGISTERED,
                event
        );
    }

    @Test
    void publishPasswordResetEmail_sendsToResetRoutingKey() {
        EmailEvent event = new EmailEvent("rohan@example.com", "Rohan", "PASSWORD_RESET");

        eventPublisher.publishPasswordResetEmail(event);

        verify(rabbitTemplate).convertAndSend(
                RabbitMQConfig.NOTES_EXCHANGE,
                RabbitMQConfig.ROUTING_KEY_PASSWORD_RESET,
                event
        );
    }

    @Test
    void publishReminderEvent_sendsToReminderRoutingKey() {
        ReminderEvent event = new ReminderEvent(10L, 1L, "Meeting", "Starts in 10 mins");

        eventPublisher.publishReminderEvent(event);

        verify(rabbitTemplate).convertAndSend(
                RabbitMQConfig.NOTES_EXCHANGE,
                RabbitMQConfig.ROUTING_KEY_REMINDER_CREATED,
                event
        );
    }

    @Test
    void publishAuditEvent_sendsToAuditRoutingKey() {
        NoteAuditEvent event = new NoteAuditEvent(10L, 1L, "NOTE_CREATED");

        eventPublisher.publishAuditEvent(event);

        verify(rabbitTemplate).convertAndSend(
                RabbitMQConfig.NOTES_EXCHANGE,
                RabbitMQConfig.ROUTING_KEY_NOTE_AUDIT,
                event
        );
    }
}
