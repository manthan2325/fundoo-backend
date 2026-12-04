package org.example.discovery;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

import static org.junit.jupiter.api.Assertions.*;

class DiscoveryServerApplicationTest {

    @Test
    void hasEnableEurekaServerAnnotation() {
        assertTrue(DiscoveryServerApplication.class.isAnnotationPresent(EnableEurekaServer.class));
    }
}
