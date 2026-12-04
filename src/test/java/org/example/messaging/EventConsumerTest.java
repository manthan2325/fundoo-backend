package org.example.messaging;

import org.example.config.RabbitMQConfig;
import org.example.messaging.event.EmailEvent;
import org.example.messaging.event.NoteAuditEvent;
import org.example.messaging.event.ReminderEvent;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.annotation.RabbitListener;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

class EventConsumerTest {

    private final EventConsumer consumer = new EventConsumer();

    @Test
    void rabbitListenersAreBoundToExpectedQueues() throws NoSuchMethodException {
        Method emailMethod = EventConsumer.class.getMethod("handleEmailEvent", EmailEvent.class);
        Method reminderMethod = EventConsumer.class.getMethod("handleReminderEvent", ReminderEvent.class);
        Method auditMethod = EventConsumer.class.getMethod("handleAuditEvent", NoteAuditEvent.class);

        assertArrayEquals(
                new String[]{RabbitMQConfig.EMAIL_QUEUE},
                emailMethod.getAnnotation(RabbitListener.class).queues()
        );
        assertArrayEquals(
                new String[]{RabbitMQConfig.REMINDER_QUEUE},
                reminderMethod.getAnnotation(RabbitListener.class).queues()
        );
        assertArrayEquals(
                new String[]{RabbitMQConfig.AUDIT_QUEUE},
                auditMethod.getAnnotation(RabbitListener.class).queues()
        );
    }

    @Test
    void consumersHandleEventsWithoutThrowing() {
        assertDoesNotThrow(() -> consumer.handleEmailEvent(
                new EmailEvent("rohan@example.com", "Rohan", "USER_REGISTERED")));
        assertDoesNotThrow(() -> consumer.handleReminderEvent(
                new ReminderEvent(10L, 1L, "Meeting", "Reminder triggered")));
        assertDoesNotThrow(() -> consumer.handleAuditEvent(
                new NoteAuditEvent(10L, 1L, "NOTE_CREATED")));
    }
}
