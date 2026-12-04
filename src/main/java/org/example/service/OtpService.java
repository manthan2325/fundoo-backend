
package org.example.service;

import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;

@Service
public class OtpService {

    private final RedisService redisService;
    private final SecureRandom secureRandom = new SecureRandom();

    private static final int OTP_EXPIRY_MINUTES = 10;

    public OtpService(RedisService redisService) {
        this.redisService = redisService;
    }

    public String generateOtp(String email) {

        String otp = String.format("%06d",
                secureRandom.nextInt(1000000));

        String key = "OTP:" + email.toLowerCase();

        redisService.save(
                key,
                otp,
                Duration.ofMinutes(OTP_EXPIRY_MINUTES)
        );

        return otp;
    }

    public boolean verifyOtp(String email, String enteredOtp) {

        String key = "OTP:" + email.toLowerCase();

        String storedOtp = redisService.get(key);

        if (storedOtp == null) {
            return false;
        }

        if (storedOtp.equals(enteredOtp)) {
            redisService.delete(key);
            return true;
        }

        return false;
    }

    public void deleteOtp(String email) {
        String key = "OTP:" + email.toLowerCase();
        redisService.delete(key);
    }
}
