package org.example.service;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class NotificationClientServiceTest {

    @Test
    void fallbackNotify_returnsQueuedFallbackStatus() {
        NotificationClientService service = new NotificationClientService(mock(RestClient.class));

        String result = service.fallbackNotify(
                1L, "Reminder: Meeting", new RuntimeException("Connection refused"));

        assertEquals("QUEUED_FALLBACK", result);
    }
}
