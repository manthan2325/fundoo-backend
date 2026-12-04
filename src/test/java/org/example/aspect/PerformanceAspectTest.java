package org.example.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PerformanceAspectTest {

    private final PerformanceAspect performanceAspect = new PerformanceAspect();

    @Test
    void measureExecutionTime_proceedsAndReturnsResult() throws Throwable {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        Signature signature = mock(Signature.class);

        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.toShortString()).thenReturn("NoteServiceImpl.getAllNotes(..)");
        when(joinPoint.proceed()).thenReturn("ok-result");

        Object result = performanceAspect.measureExecutionTime(joinPoint);

        assertEquals("ok-result", result);
        verify(joinPoint, times(1)).proceed();
    }

    @Test
    void measureExecutionTime_propagatesExceptionFromTarget() throws Throwable {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        Signature signature = mock(Signature.class);

        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.toShortString()).thenReturn("NoteServiceImpl.getNoteById(..)");
        when(joinPoint.proceed()).thenThrow(new RuntimeException("not found"));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> performanceAspect.measureExecutionTime(joinPoint));

        assertEquals("not found", ex.getMessage());
        verify(joinPoint, times(1)).proceed();
    }
}
