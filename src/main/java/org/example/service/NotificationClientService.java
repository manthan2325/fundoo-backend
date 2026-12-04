package org.example.service;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class NotificationClientService {

    private static final Logger log = LoggerFactory.getLogger(NotificationClientService.class);

    private final RestClient restClient;

    public NotificationClientService() {
        this.restClient = RestClient.builder()
                .baseUrl("http://NOTIFICATION-SERVICE")
                .build();
    }

    public NotificationClientService(RestClient restClient) {
        this.restClient = restClient;
    }

    @CircuitBreaker(name = "notificationService", fallbackMethod = "fallbackNotify")
    public String sendReminderNotification(Long userId, String message) {
        return restClient.post()
                .uri("/api/notifications/reminder?userId={userId}&message={message}", userId, message)
                .retrieve()
                .body(String.class);
    }

    public String fallbackNotify(Long userId, String message, Throwable ex) {
        log.warn("Notification service unavailable for userId={}, using fallback: {}",
                userId, ex.getMessage());
        return "QUEUED_FALLBACK";
    }
}
