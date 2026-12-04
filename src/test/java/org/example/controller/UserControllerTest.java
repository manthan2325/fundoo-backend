package org.example.controller;

import org.example.controller.UserController;
import org.example.dto.request.LoginRequestDto;
import org.example.dto.request.UserRegisterRequestDto;
import org.example.dto.request.VerifyOtpRequestDto;
import org.example.dto.response.LoginResponseDto;
import org.example.dto.response.RegistrationOtpResponseDto;
import org.example.dto.response.UserResponseDto;
import org.example.service.UserService;
import org.example.util.JwtToken; // NEW import
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    // NEW: SecurityConfig needs a JwtToken bean when the web layer loads.
    @MockitoBean
    private JwtToken jwtToken;

    // ===================== REGISTER =====================

    @Test
    void shouldRegisterUserSuccessfully() throws Exception {

        when(userService.register(any(UserRegisterRequestDto.class)))
                .thenReturn(new RegistrationOtpResponseDto(
                        "OTP sent successfully to your registered email. Verify within 10 minutes."
                ));

        String body = """
                {
                    "firstName": "Rohan",
                    "email": "rohan@example.com",
                    "password": "secret123"
                }
                """;

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message")
                        .value("OTP sent successfully to your registered email. Verify within 10 minutes."))
                .andExpect(jsonPath("$.otp").doesNotExist());

        verify(userService).register(any(UserRegisterRequestDto.class));
    }

    @Test
    void shouldRejectRegistrationWithoutEmail() throws Exception {

        String body = """
                {
                    "firstName": "Rohan",
                    "password": "secret123"
                }
                """;

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verify(userService, never()).register(any());
    }

    @Test
    void shouldRejectRegistrationWithInvalidEmail() throws Exception {

        String body = """
                {
                    "firstName": "Rohan",
                    "email": "invalid-email",
                    "password": "secret123"
                }
                """;

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verify(userService, never()).register(any());
    }

    @Test
    void shouldRejectRegistrationWithBlankFirstName() throws Exception {

        String body = """
                {
                    "firstName": " ",
                    "email": "rohan@example.com",
                    "password": "secret123"
                }
                """;

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verify(userService, never()).register(any());
    }

    @Test
    void shouldRejectRegistrationWithBlankPassword() throws Exception {

        String body = """
                {
                    "firstName": "Rohan",
                    "email": "rohan@example.com",
                    "password": ""
                }
                """;

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verify(userService, never()).register(any());
    }

    @Test
    void shouldRejectRegistrationWithoutBody() throws Exception {

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verify(userService, never()).register(any());
    }

    @Test
    void shouldRejectRegistrationWithWrongContentType() throws Exception {

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("firstName=Rohan"))
                .andExpect(status().isUnsupportedMediaType());

        verify(userService, never()).register(any());
    }

    // ===================== VERIFY OTP =====================

    @Test
    void shouldVerifyOtpSuccessfully() throws Exception {

        when(userService.verifyOtp(any(VerifyOtpRequestDto.class)))
                .thenReturn(new UserResponseDto(
                        1L,
                        "Rohan",
                        "rohan@example.com"
                ));

        String body = """
                {
                    "email": "rohan@example.com",
                    "otp": "123456"
                }
                """;

        mockMvc.perform(post("/api/users/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.firstName").value("Rohan"))
                .andExpect(jsonPath("$.email").value("rohan@example.com"));

        verify(userService).verifyOtp(any(VerifyOtpRequestDto.class));
    }

    @Test
    void shouldRejectOtpWithInvalidEmail() throws Exception {

        String body = """
                {
                    "email": "invalid-email",
                    "otp": "123456"
                }
                """;

        mockMvc.perform(post("/api/users/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verify(userService, never()).verifyOtp(any());
    }

    @Test
    void shouldRejectOtpWithInvalidFormat() throws Exception {

        String body = """
                {
                    "email": "rohan@example.com",
                    "otp": "123"
                }
                """;

        mockMvc.perform(post("/api/users/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verify(userService, never()).verifyOtp(any());
    }

    @Test
    void shouldRejectOtpWithoutEmail() throws Exception {

        String body = """
                {
                    "otp": "123456"
                }
                """;

        mockMvc.perform(post("/api/users/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verify(userService, never()).verifyOtp(any());
    }

    // ===================== LOGIN =====================

    @Test
    void shouldLoginSuccessfully() throws Exception {

        when(userService.login(any(LoginRequestDto.class)))
                .thenReturn(new LoginResponseDto(
                        "sample-token",
                        "Login successful"
                ));

        String body = """
                {
                    "email": "rohan@example.com",
                    "password": "secret123"
                }
                """;

        mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("sample-token"))
                .andExpect(jsonPath("$.message").value("Login successful"));

        verify(userService).login(any(LoginRequestDto.class));
    }

    @Test
    void shouldRejectLoginWithInvalidEmail() throws Exception {

        String body = """
                {
                    "email": "wrong-email",
                    "password": "secret123"
                }
                """;

        mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verify(userService, never()).login(any());
    }

    @Test
    void shouldRejectLoginWithBlankPassword() throws Exception {

        String body = """
                {
                    "email": "rohan@example.com",
                    "password": " "
                }
                """;

        mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verify(userService, never()).login(any());
    }

    @Test
    void shouldRejectLoginWithoutBody() throws Exception {

        mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verify(userService, never()).login(any());
    }
}