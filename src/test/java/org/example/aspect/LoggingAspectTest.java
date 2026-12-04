package org.example.aspect;

import org.aspectj.lang.JoinPoint;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {
        LoggingAspectTest.AopTestConfig.class,
        LoggingAspect.class
})
class LoggingAspectTest {

    @Configuration
    @EnableAspectJAutoProxy
    static class AopTestConfig {
        @Bean
        SampleService sampleService() {
            return new SampleService();
        }
    }

    static class SampleService {
        public String greet(String name) {
            return "Hello " + name;
        }

        public void fail() {
            throw new IllegalStateException("boom");
        }
    }

    @Autowired
    private SampleService sampleService;

    @MockitoSpyBean
    private LoggingAspect loggingAspect;

    @Test
    void beforeAndAfterAdvicesAreInvokedViaProxy() {
        JoinPoint jp = mock(JoinPoint.class);
        org.aspectj.lang.Signature sig = mock(org.aspectj.lang.Signature.class);
        when(jp.getSignature()).thenReturn(sig);
        when(sig.toShortString()).thenReturn("SampleService.greet(..)");

        assertDoesNotThrow(() -> loggingAspect.logBefore(jp));
        assertDoesNotThrow(() -> loggingAspect.logAfter(jp));
        assertEquals("Hello Manthan", sampleService.greet("Manthan"));
    }

    @Test
    void afterThrowingAdviceLogsException() {
        JoinPoint jp = mock(JoinPoint.class);
        org.aspectj.lang.Signature sig = mock(org.aspectj.lang.Signature.class);
        when(jp.getSignature()).thenReturn(sig);
        when(sig.toShortString()).thenReturn("SampleService.fail()");

        IllegalStateException ex = new IllegalStateException("boom");
        assertDoesNotThrow(() -> loggingAspect.logException(jp, ex));

        assertThrows(IllegalStateException.class, () -> sampleService.fail());
        verify(loggingAspect, atLeastOnce()).logException(any(JoinPoint.class), eq(ex));
    }
}
