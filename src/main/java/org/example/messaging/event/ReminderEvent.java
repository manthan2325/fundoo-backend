package org.example.messaging.event;

import java.io.Serializable;

public record ReminderEvent(
        Long noteId,
        Long userId,
        String title,
        String message
) implements Serializable {
}
