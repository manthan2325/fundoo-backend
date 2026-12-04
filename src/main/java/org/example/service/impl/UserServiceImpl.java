package org.example.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.example.dto.request.LoginRequestDto;
import org.example.dto.request.PendingRegistration;
import org.example.dto.request.UserRegisterRequestDto;
import org.example.dto.request.VerifyOtpRequestDto;

import org.example.dto.response.LoginResponseDto;
import org.example.dto.response.RegistrationOtpResponseDto;
import org.example.dto.response.UserResponseDto;

import org.example.entity.UserEntity;

import org.example.exception.InValidCredentialsException;
import org.example.exception.UserAlreadyExistsException;
import org.example.exception.UserNotFoundException;
import org.example.messaging.EventPublisher;
import org.example.messaging.event.EmailEvent;
import org.example.repository.UserRepository;

import org.example.service.EmailService;
import org.example.service.OtpService;
import org.example.service.RedisService;
import org.example.service.UserService;

import org.example.util.JwtToken;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Locale;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtToken jwtToken;
    private final OtpService otpService;
    private final RedisService redisService;
    private final ObjectMapper objectMapper;
    private final EmailService emailService;
    private final EventPublisher eventPublisher;

    public UserServiceImpl(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtToken jwtToken,
            OtpService otpService,
            RedisService redisService,
            ObjectMapper objectMapper,
            EmailService emailService,
            EventPublisher eventPublisher
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtToken = jwtToken;
        this.otpService = otpService;
        this.redisService = redisService;
        this.objectMapper = objectMapper;
        this.emailService = emailService;
        this.eventPublisher = eventPublisher;
    }

    // ===================== REGISTER =====================

    @Override
    public RegistrationOtpResponseDto register(
            UserRegisterRequestDto requestDto
    ) {

        String email = requestDto.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.findByEmail(email).isPresent()) {
            throw new UserAlreadyExistsException(
                    "Email already registered"
            );
        }

        String hashedPassword =
                passwordEncoder.encode(requestDto.getPassword());

        PendingRegistration pendingRegistration =
                new PendingRegistration(
                        requestDto.getFirstName(),
                        email,
                        hashedPassword
                );

        String pendingKey = "PENDING_REGISTRATION:" + email;

        try {
            String pendingJson =
                    objectMapper.writeValueAsString(pendingRegistration);

            redisService.save(
                    pendingKey,
                    pendingJson,
                    Duration.ofMinutes(10)
            );

        } catch (JsonProcessingException e) {
            throw new RuntimeException(
                    "Unable to save pending registration", e
            );
        }

        String otp = otpService.generateOtp(email);

        try {
            emailService.sendOtp(email, otp);

        } catch (RuntimeException e) {

            otpService.deleteOtp(email);
            redisService.delete(pendingKey);

            throw new RuntimeException(
                    "Unable to send OTP email. Please try again.", e
            );
        }

        return new RegistrationOtpResponseDto(
                "OTP sent successfully to your registered email. Verify within 10 minutes."
        );
    }

    // ===================== VERIFY OTP =====================

    @Override
    @Transactional
    public UserResponseDto verifyOtp(
            VerifyOtpRequestDto requestDto
    ) {

        String email = requestDto.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        String pendingKey = "PENDING_REGISTRATION:" + email;

        String pendingJson = redisService.get(pendingKey);

        if (pendingJson == null) {
            throw new UserNotFoundException(
                    "Registration expired or not found"
            );
        }

        boolean validOtp = otpService.verifyOtp(
                email,
                requestDto.getOtp()
        );

        if (!validOtp) {
            throw new InValidCredentialsException(
                    "Invalid or expired OTP"
            );
        }

        try {
            PendingRegistration pending =
                    objectMapper.readValue(
                            pendingJson,
                            PendingRegistration.class
                    );

            if (userRepository.findByEmail(email).isPresent()) {
                redisService.delete(pendingKey);

                throw new UserAlreadyExistsException(
                        "Email already registered"
                );
            }

            UserEntity user = new UserEntity();

            user.setFirstName(pending.getFirstName());
            user.setEmail(pending.getEmail());
            user.setPassword(pending.getPassword());

            UserEntity savedUser = userRepository.save(user);

            redisService.delete(pendingKey);

            return new UserResponseDto(
                    savedUser.getId(),
                    savedUser.getFirstName(),
                    savedUser.getEmail()
            );

        } catch (JsonProcessingException e) {
            throw new RuntimeException(
                    "Unable to process pending registration", e
            );
        }
    }

    // ===================== LOGIN =====================

    @Override
    public LoginResponseDto login(LoginRequestDto requestDto) {

        String email = requestDto.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        UserEntity user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UserNotFoundException("User not found")
                );

        if (!passwordEncoder.matches(
                requestDto.getPassword(),
                user.getPassword()
        )) {
            throw new InValidCredentialsException(
                    "Password is wrong for the user"
            );
        }

        return new LoginResponseDto(
                jwtToken.generateToken(user.getId()),
                "Login successful"
        );
    }
}