package org.example.service;

import org.example.dto.request.LoginRequestDto;
import org.example.dto.request.UserRegisterRequestDto;
import org.example.dto.request.VerifyOtpRequestDto;
import org.example.dto.response.LoginResponseDto;
import org.example.dto.response.RegistrationOtpResponseDto;
import org.example.dto.response.UserResponseDto;

public interface UserService {

    RegistrationOtpResponseDto register(
            UserRegisterRequestDto registerrequestdto
    );

    UserResponseDto verifyOtp(VerifyOtpRequestDto requestDto);

    LoginResponseDto login(LoginRequestDto loginrequestDto);
}