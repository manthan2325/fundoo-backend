package org.example.messaging;

import org.example.config.RabbitMQConfig;
import org.example.messaging.event.EmailEvent;
import org.example.messaging.event.NoteAuditEvent;
import org.example.messaging.event.ReminderEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class EventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public EventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishRegistrationEmail(EmailEvent event) {
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.NOTES_EXCHANGE,
                RabbitMQConfig.ROUTING_KEY_USER_REGISTERED,
                event
        );
    }

    public void publishPasswordResetEmail(EmailEvent event) {
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.NOTES_EXCHANGE,
                RabbitMQConfig.ROUTING_KEY_PASSWORD_RESET,
                event
        );
    }

    public void publishReminderEvent(ReminderEvent event) {
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.NOTES_EXCHANGE,
                RabbitMQConfig.ROUTING_KEY_REMINDER_CREATED,
                event
        );
    }

    public void publishAuditEvent(NoteAuditEvent event) {
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.NOTES_EXCHANGE,
                RabbitMQConfig.ROUTING_KEY_NOTE_AUDIT,
                event
        );
    }
}
