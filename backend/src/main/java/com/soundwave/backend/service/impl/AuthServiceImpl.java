package com.soundwave.backend.service.impl;

import com.soundwave.backend.dto.request.LoginRequest;
import com.soundwave.backend.dto.request.RegisterRequest;
import com.soundwave.backend.dto.response.AuthResponse;
import com.soundwave.backend.dto.response.UserResponse;
import com.soundwave.backend.entity.Role;
import com.soundwave.backend.entity.User;
import com.soundwave.backend.exception.ConflictException;
import com.soundwave.backend.exception.NotFoundException;
import com.soundwave.backend.mapper.Mappers;
import com.soundwave.backend.repository.UserRepository;
import com.soundwave.backend.security.JwtService;
import com.soundwave.backend.security.SecurityUser;
import com.soundwave.backend.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new ConflictException("Имя пользователя '%s' уже занято".formatted(request.username()));
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new ConflictException("Email уже зарегистрирован");
        }
        User user = new User();
        user.setUsername(request.username());
        user.setEmail(request.email());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setDisplayName(request.displayName() != null && !request.displayName().isBlank()
                ? request.displayName()
                : request.username());
        user.setRole(Role.USER);
        userRepository.save(user);
        return buildAuthResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.login(), request.password()));
        User user = userRepository.findByUsernameOrEmail(request.login(), request.login())
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        return buildAuthResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse me(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        return Mappers.toUserResponse(user);
    }

    private AuthResponse buildAuthResponse(User user) {
        String token = jwtService.generateToken(SecurityUser.from(user));
        return new AuthResponse(token, Mappers.toUserResponse(user));
    }
}
