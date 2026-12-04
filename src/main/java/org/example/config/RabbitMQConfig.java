package org.example.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String NOTES_EXCHANGE = "fundoo.notes.exchange";

    public static final String EMAIL_QUEUE = "fundoo.email.queue";
    public static final String REMINDER_QUEUE = "fundoo.reminder.queue";
    public static final String AUDIT_QUEUE = "fundoo.audit.queue";

    public static final String ROUTING_KEY_USER_REGISTERED = "user.registered";
    public static final String ROUTING_KEY_PASSWORD_RESET = "user.password.reset";
    public static final String ROUTING_KEY_REMINDER_CREATED = "reminder.created";
    public static final String ROUTING_KEY_NOTE_AUDIT = "note.audit";

    @Bean
    public DirectExchange notesExchange() {
        return new DirectExchange(NOTES_EXCHANGE);
    }

    @Bean
    public Queue emailQueue() {
        return new Queue(EMAIL_QUEUE, true);
    }

    @Bean
    public Queue reminderQueue() {
        return new Queue(REMINDER_QUEUE, true);
    }

    @Bean
    public Queue auditQueue() {
        return new Queue(AUDIT_QUEUE, true);
    }

    @Bean
    public Binding userRegisteredBinding(Queue emailQueue, DirectExchange notesExchange) {
        return BindingBuilder.bind(emailQueue)
                .to(notesExchange)
                .with(ROUTING_KEY_USER_REGISTERED);
    }

    @Bean
    public Binding passwordResetBinding(Queue emailQueue, DirectExchange notesExchange) {
        return BindingBuilder.bind(emailQueue)
                .to(notesExchange)
                .with(ROUTING_KEY_PASSWORD_RESET);
    }

    @Bean
    public Binding reminderBinding(Queue reminderQueue, DirectExchange notesExchange) {
        return BindingBuilder.bind(reminderQueue)
                .to(notesExchange)
                .with(ROUTING_KEY_REMINDER_CREATED);
    }

    @Bean
    public Binding auditBinding(Queue auditQueue, DirectExchange notesExchange) {
        return BindingBuilder.bind(auditQueue)
                .to(notesExchange)
                .with(ROUTING_KEY_NOTE_AUDIT);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
