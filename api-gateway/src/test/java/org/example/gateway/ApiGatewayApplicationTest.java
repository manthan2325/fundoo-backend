package org.example.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

import static org.junit.jupiter.api.Assertions.*;

class ApiGatewayApplicationTest {

    @Test
    void hasEnableDiscoveryClientAnnotation() {
        assertTrue(ApiGatewayApplication.class.isAnnotationPresent(EnableDiscoveryClient.class));
    }
}
