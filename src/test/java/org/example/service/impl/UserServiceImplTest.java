
package org.example.service.impl;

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
import org.example.util.JwtToken;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtToken jwtToken;

    @Mock
    private OtpService otpService;

    @Mock
    private RedisService redisService;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private EmailService emailService;

    @Mock
    private EventPublisher eventPublisher;

    @InjectMocks
    private UserServiceImpl userService;

    private UserEntity userEntity(
            Long id, String firstName, String email, String password) {

        UserEntity user = new UserEntity();
        user.setId(id);
        user.setFirstName(firstName);
        user.setEmail(email);
        user.setPassword(password);
        return user;
    }

    private LoginRequestDto loginRequest(String email, String password) {
        LoginRequestDto dto = new LoginRequestDto();
        dto.setEmail(email);
        dto.setPassword(password);
        return dto;
    }

    private VerifyOtpRequestDto verifyRequest(String email, String otp) {
        VerifyOtpRequestDto dto = new VerifyOtpRequestDto();
        dto.setEmail(email);
        dto.setOtp(otp);
        return dto;
    }

    // ===================== REGISTER =====================

    @Test
    void shouldRegisterNewUserAndGenerateOtp() throws Exception {

        UserRegisterRequestDto request =
                new UserRegisterRequestDto(
                        "Rohan",
                        "rohan@example.com",
                        "secret123"
                );

        when(userRepository.findByEmail("rohan@example.com"))
                .thenReturn(Optional.empty());

        when(passwordEncoder.encode("secret123"))
                .thenReturn("hashed-secret");

        when(objectMapper.writeValueAsString(any(PendingRegistration.class)))
                .thenReturn("{\"firstName\":\"Rohan\"}");

        when(otpService.generateOtp("rohan@example.com"))
                .thenReturn("123456");

        RegistrationOtpResponseDto response =
                userService.register(request);

        assertEquals(
                "OTP sent successfully to your registered email. Verify within 10 minutes.",
                response.getMessage()
        );

        verify(redisService).save(
                eq("PENDING_REGISTRATION:rohan@example.com"),
                anyString(),
                any(Duration.class)
        );

        verify(otpService).generateOtp("rohan@example.com");
        verify(emailService).sendOtp("rohan@example.com", "123456");
        verify(userRepository, never()).save(any(UserEntity.class));
    }

    @Test
    void shouldRejectDuplicateEmailDuringRegistration() {

        UserRegisterRequestDto request =
                new UserRegisterRequestDto(
                        "Rohan",
                        "rohan@example.com",
                        "secret123"
                );

        when(userRepository.findByEmail("rohan@example.com"))
                .thenReturn(Optional.of(
                        userEntity(1L, "Rohan", "rohan@example.com", "hashed")
                ));

        assertThrows(
                UserAlreadyExistsException.class,
                () -> userService.register(request)
        );

        verify(passwordEncoder, never()).encode(anyString());
        verify(redisService, never()).save(anyString(), anyString(), any());
        verify(otpService, never()).generateOtp(anyString());
    }

    @Test
    void shouldStoreEncodedPasswordInPendingRegistration() throws Exception {

        UserRegisterRequestDto request =
                new UserRegisterRequestDto(
                        "Rohan",
                        "rohan@example.com",
                        "secret123"
                );

        when(userRepository.findByEmail("rohan@example.com"))
                .thenReturn(Optional.empty());

        when(passwordEncoder.encode("secret123"))
                .thenReturn("hashed-secret");

        when(objectMapper.writeValueAsString(any(PendingRegistration.class)))
                .thenReturn("{}");

        when(otpService.generateOtp(anyString()))
                .thenReturn("123456");

        userService.register(request);

        ArgumentCaptor<PendingRegistration> captor =
                ArgumentCaptor.forClass(PendingRegistration.class);

        verify(objectMapper).writeValueAsString(captor.capture());

        assertEquals("Rohan", captor.getValue().getFirstName());
        assertEquals("rohan@example.com", captor.getValue().getEmail());
        assertEquals("hashed-secret", captor.getValue().getPassword());
    }

    // ===================== VERIFY OTP =====================

    @Test
    void shouldVerifyOtpAndSaveUser() throws Exception {

        String pendingJson = """
                {
                    "firstName": "Rohan",
                    "email": "rohan@example.com",
                    "password": "hashed-secret"
                }
                """;

        PendingRegistration pending =
                new PendingRegistration(
                        "Rohan",
                        "rohan@example.com",
                        "hashed-secret"
                );

        when(redisService.get("PENDING_REGISTRATION:rohan@example.com"))
                .thenReturn(pendingJson);

        when(otpService.verifyOtp("rohan@example.com", "123456"))
                .thenReturn(true);

        when(objectMapper.readValue(
                pendingJson,
                PendingRegistration.class
        )).thenReturn(pending);

        when(userRepository.findByEmail("rohan@example.com"))
                .thenReturn(Optional.empty());

        when(userRepository.save(any(UserEntity.class)))
                .thenReturn(userEntity(
                        1L,
                        "Rohan",
                        "rohan@example.com",
                        "hashed-secret"
                ));

        UserResponseDto response =
                userService.verifyOtp(
                        verifyRequest("rohan@example.com", "123456")
                );

        assertEquals(1L, response.getId());
        assertEquals("Rohan", response.getFirstName());
        assertEquals("rohan@example.com", response.getEmail());

        verify(userRepository).save(any(UserEntity.class));
        verify(redisService).delete(
                "PENDING_REGISTRATION:rohan@example.com"
        );
    }

    @Test
    void shouldRejectVerificationWhenPendingRegistrationExpired() {

        when(redisService.get("PENDING_REGISTRATION:rohan@example.com"))
                .thenReturn(null);

        assertThrows(
                UserNotFoundException.class,
                () -> userService.verifyOtp(
                        verifyRequest("rohan@example.com", "123456")
                )
        );

        verify(otpService, never()).verifyOtp(anyString(), anyString());
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldRejectInvalidOtp() {

        when(redisService.get("PENDING_REGISTRATION:rohan@example.com"))
                .thenReturn("{}");

        when(otpService.verifyOtp("rohan@example.com", "111111"))
                .thenReturn(false);

        assertThrows(
                InValidCredentialsException.class,
                () -> userService.verifyOtp(
                        verifyRequest("rohan@example.com", "111111")
                )
        );

        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldRejectDuplicateEmailDuringOtpVerification() throws Exception {

        String pendingJson = "{}";

        when(redisService.get("PENDING_REGISTRATION:rohan@example.com"))
                .thenReturn(pendingJson);

        when(otpService.verifyOtp("rohan@example.com", "123456"))
                .thenReturn(true);

        when(objectMapper.readValue(
                pendingJson,
                PendingRegistration.class
        )).thenReturn(new PendingRegistration(
                "Rohan",
                "rohan@example.com",
                "hashed-secret"
        ));

        when(userRepository.findByEmail("rohan@example.com"))
                .thenReturn(Optional.of(
                        userEntity(1L, "Rohan", "rohan@example.com", "hashed")
                ));

        assertThrows(
                UserAlreadyExistsException.class,
                () -> userService.verifyOtp(
                        verifyRequest("rohan@example.com", "123456")
                )
        );

        verify(userRepository, never()).save(any());
        verify(redisService).delete(
                "PENDING_REGISTRATION:rohan@example.com"
        );
    }

    // ===================== LOGIN =====================

    @Test
    void shouldLoginWithCorrectPassword() {

        UserEntity stored = userEntity(
                1L,
                "Rohan",
                "rohan@example.com",
                "hashed-secret"
        );

        when(userRepository.findByEmail("rohan@example.com"))
                .thenReturn(Optional.of(stored));

        when(passwordEncoder.matches("secret123", "hashed-secret"))
                .thenReturn(true);

        when(jwtToken.generateToken(1L))
                .thenReturn("jwt-token");

        LoginResponseDto response =
                userService.login(
                        loginRequest("rohan@example.com", "secret123")
                );

        assertEquals("jwt-token", response.getToken());
        assertEquals("Login successful", response.getMessage());
    }

    @Test
    void shouldRejectLoginForUnknownUser() {

        when(userRepository.findByEmail("nobody@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                UserNotFoundException.class,
                () -> userService.login(
                        loginRequest("nobody@example.com", "secret123")
                )
        );

        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(jwtToken, never()).generateToken(anyLong());
    }

    @Test
    void shouldRejectLoginWithWrongPassword() {

        UserEntity stored = userEntity(
                1L,
                "Rohan",
                "rohan@example.com",
                "hashed-secret"
        );

        when(userRepository.findByEmail("rohan@example.com"))
                .thenReturn(Optional.of(stored));

        when(passwordEncoder.matches("wrong-pass", "hashed-secret"))
                .thenReturn(false);

        assertThrows(
                InValidCredentialsException.class,
                () -> userService.login(
                        loginRequest("rohan@example.com", "wrong-pass")
                )
        );

        verify(jwtToken, never()).generateToken(anyLong());
    }
}
