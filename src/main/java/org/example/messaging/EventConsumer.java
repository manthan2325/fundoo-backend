package org.example.messaging;

import org.example.config.RabbitMQConfig;
import org.example.messaging.event.EmailEvent;
import org.example.messaging.event.NoteAuditEvent;
import org.example.messaging.event.ReminderEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class EventConsumer {

    private static final Logger log = LoggerFactory.getLogger(EventConsumer.class);

    @RabbitListener(queues = RabbitMQConfig.EMAIL_QUEUE)
    public void handleEmailEvent(EmailEvent event) {
        log.info("Async email event [{}] received for user: {}", event.eventType(), event.email());
    }

    @RabbitListener(queues = RabbitMQConfig.REMINDER_QUEUE)
    public void handleReminderEvent(ReminderEvent event) {
        log.info("Async reminder notification for noteId={} userId={}: {}",
                event.noteId(), event.userId(), event.message());
    }

    @RabbitListener(queues = RabbitMQConfig.AUDIT_QUEUE)
    public void handleAuditEvent(NoteAuditEvent event) {
        log.info("Async note audit event: action={} noteId={} userId={}",
                event.action(), event.noteId(), event.userId());
    }
}
