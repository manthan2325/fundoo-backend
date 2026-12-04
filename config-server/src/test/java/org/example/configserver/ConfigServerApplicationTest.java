package org.example.configserver;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.config.server.EnableConfigServer;

import static org.junit.jupiter.api.Assertions.*;

class ConfigServerApplicationTest {

    @Test
    void hasEnableConfigServerAnnotation() {
        assertTrue(ConfigServerApplication.class.isAnnotationPresent(EnableConfigServer.class));
    }
}
