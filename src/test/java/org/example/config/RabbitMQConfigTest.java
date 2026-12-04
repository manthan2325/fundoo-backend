package org.example.config;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;

import static org.junit.jupiter.api.Assertions.*;

class RabbitMQConfigTest {

    private final RabbitMQConfig config = new RabbitMQConfig();

    @Test
    void createsNotesDirectExchange() {
        DirectExchange exchange = config.notesExchange();
        assertEquals(RabbitMQConfig.NOTES_EXCHANGE, exchange.getName());
    }

    @Test
    void createsDurableQueues() {
        Queue emailQueue = config.emailQueue();
        Queue reminderQueue = config.reminderQueue();
        Queue auditQueue = config.auditQueue();

        assertEquals(RabbitMQConfig.EMAIL_QUEUE, emailQueue.getName());
        assertTrue(emailQueue.isDurable());

        assertEquals(RabbitMQConfig.REMINDER_QUEUE, reminderQueue.getName());
        assertTrue(reminderQueue.isDurable());

        assertEquals(RabbitMQConfig.AUDIT_QUEUE, auditQueue.getName());
        assertTrue(auditQueue.isDurable());
    }

    @Test
    void bindsQueuesToExchangeWithExpectedRoutingKeys() {
        DirectExchange exchange = config.notesExchange();

        Binding regBinding = config.userRegisteredBinding(config.emailQueue(), exchange);
        assertEquals(RabbitMQConfig.EMAIL_QUEUE, regBinding.getDestination());
        assertEquals(RabbitMQConfig.NOTES_EXCHANGE, regBinding.getExchange());
        assertEquals(RabbitMQConfig.ROUTING_KEY_USER_REGISTERED, regBinding.getRoutingKey());

        Binding resetBinding = config.passwordResetBinding(config.emailQueue(), exchange);
        assertEquals(RabbitMQConfig.ROUTING_KEY_PASSWORD_RESET, resetBinding.getRoutingKey());

        Binding reminderBinding = config.reminderBinding(config.reminderQueue(), exchange);
        assertEquals(RabbitMQConfig.REMINDER_QUEUE, reminderBinding.getDestination());
        assertEquals(RabbitMQConfig.ROUTING_KEY_REMINDER_CREATED, reminderBinding.getRoutingKey());

        Binding auditBinding = config.auditBinding(config.auditQueue(), exchange);
        assertEquals(RabbitMQConfig.AUDIT_QUEUE, auditBinding.getDestination());
        assertEquals(RabbitMQConfig.ROUTING_KEY_NOTE_AUDIT, auditBinding.getRoutingKey());
    }

    @Test
    void providesJacksonJsonMessageConverter() {
        assertInstanceOf(JacksonJsonMessageConverter.class, config.jsonMessageConverter());
    }
}
