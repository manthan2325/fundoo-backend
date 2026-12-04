package org.example;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

import static org.junit.jupiter.api.Assertions.*;

class SpringCloudSetupTest {

    @Test
    void applicationHasEnableDiscoveryClientAnnotation() {
        assertTrue(FundooNotesApplication.class.isAnnotationPresent(EnableDiscoveryClient.class));
    }
}
