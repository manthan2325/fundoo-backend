package org.example.messaging.event;

import java.io.Serializable;

public record NoteAuditEvent(
        Long noteId,
        Long userId,
        String action
) implements Serializable {
}
