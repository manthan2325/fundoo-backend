package org.example.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OtpServiceTest {

    @Mock
    private RedisService redisService;

    @InjectMocks
    private OtpService otpService;

    @Test
    void generateOtp_returnsSixDigitNumericOtp() {
        String otp = otpService.generateOtp("user@example.com");

        assertEquals(6, otp.length());
        assertTrue(otp.matches("\\d{6}"));
    }

    @Test
    void generateOtp_storesOtpUnderLowercasedKeyWithTenMinuteTtl() {
        String otp = otpService.generateOtp("User@Example.COM");

        ArgumentCaptor<Duration> ttl = ArgumentCaptor.forClass(Duration.class);
        verify(redisService).save(eq("OTP:user@example.com"), eq(otp), ttl.capture());
        assertEquals(Duration.ofMinutes(10), ttl.getValue());
    }

    @Test
    void verifyOtp_correctOtp_returnsTrueAndDeletesKey() {
        when(redisService.get("OTP:user@example.com")).thenReturn("123456");

        assertTrue(otpService.verifyOtp("User@Example.com", "123456"));
        verify(redisService).delete("OTP:user@example.com");
    }

    @Test
    void verifyOtp_wrongOtp_returnsFalseAndKeepsKey() {
        when(redisService.get("OTP:user@example.com")).thenReturn("123456");

        assertFalse(otpService.verifyOtp("user@example.com", "654321"));
        verify(redisService, never()).delete(anyString());
    }

    @Test
    void verifyOtp_noStoredOtp_returnsFalse() {
        when(redisService.get("OTP:user@example.com")).thenReturn(null);

        assertFalse(otpService.verifyOtp("user@example.com", "123456"));
        verify(redisService, never()).delete(anyString());
    }

    @Test
    void verifyOtp_isOneTimeUse() {
        when(redisService.get("OTP:user@example.com"))
                .thenReturn("123456")
                .thenReturn(null); // deleted after first success

        assertTrue(otpService.verifyOtp("user@example.com", "123456"));
        assertFalse(otpService.verifyOtp("user@example.com", "123456"));
    }

    @Test
    void deleteOtp_deletesLowercasedKey() {
        otpService.deleteOtp("User@Example.com");

        verify(redisService).delete("OTP:user@example.com");
    }
}