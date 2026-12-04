package org.example.controller;

import jakarta.validation.Valid;
import org.example.dto.request.LoginRequestDto;
import org.example.dto.request.UserRegisterRequestDto;
import org.example.dto.request.VerifyOtpRequestDto;
import org.example.dto.response.LoginResponseDto;
import org.example.dto.response.RegistrationOtpResponseDto;
import org.example.dto.response.UserResponseDto;
import org.example.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public ResponseEntity<RegistrationOtpResponseDto> register(
            @Valid @RequestBody UserRegisterRequestDto requestDto
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(userService.register(requestDto));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<UserResponseDto> verifyOtp(
            @Valid @RequestBody VerifyOtpRequestDto requestDto
    ) {
        return ResponseEntity.ok(userService.verifyOtp(requestDto));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDto> login(
            @Valid @RequestBody LoginRequestDto requestDto
    ) {
        return ResponseEntity.ok(userService.login(requestDto));
    }
}