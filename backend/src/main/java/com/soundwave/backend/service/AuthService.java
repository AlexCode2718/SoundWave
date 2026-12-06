package com.soundwave.backend.service;

import com.soundwave.backend.dto.request.LoginRequest;
import com.soundwave.backend.dto.request.RegisterRequest;
import com.soundwave.backend.dto.response.AuthResponse;
import com.soundwave.backend.dto.response.UserResponse;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    UserResponse me(Long userId);
}
