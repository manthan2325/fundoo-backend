package org.example.messaging.event;

import java.io.Serializable;

public record EmailEvent(
        String email,
        String firstName,
        String eventType
) implements Serializable {
}
