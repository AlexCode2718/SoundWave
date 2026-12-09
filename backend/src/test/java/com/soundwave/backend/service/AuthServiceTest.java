package com.soundwave.backend.service;

import com.soundwave.backend.dto.request.LoginRequest;
import com.soundwave.backend.dto.request.RegisterRequest;
import com.soundwave.backend.dto.response.AuthResponse;
import com.soundwave.backend.entity.Role;
import com.soundwave.backend.entity.User;
import com.soundwave.backend.exception.ConflictException;
import com.soundwave.backend.repository.UserRepository;
import com.soundwave.backend.security.JwtService;
import com.soundwave.backend.security.SecurityUser;
import com.soundwave.backend.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthServiceImpl authService;

    @Test
    void registerCreatesUserAndReturnsToken() {
        RegisterRequest request = new RegisterRequest("ivan", "ivan@example.com", "secret1", "Иван");
        when(userRepository.existsByUsername("ivan")).thenReturn(false);
        when(userRepository.existsByEmail("ivan@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secret1")).thenReturn("$2b$encoded");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });
        when(jwtService.generateToken(any(SecurityUser.class))).thenReturn("token-123");

        AuthResponse response = authService.register(request);

        assertEquals("token-123", response.token());
        assertEquals("ivan", response.user().username());
        assertEquals(Role.USER.name(), response.user().role());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void registerWithTakenUsernameFails() {
        RegisterRequest request = new RegisterRequest("ivan", "ivan@example.com", "secret1", null);
        when(userRepository.existsByUsername("ivan")).thenReturn(true);

        assertThrows(ConflictException.class, () -> authService.register(request));
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerWithTakenEmailFails() {
        RegisterRequest request = new RegisterRequest("ivan", "ivan@example.com", "secret1", null);
        when(userRepository.existsByUsername("ivan")).thenReturn(false);
        when(userRepository.existsByEmail("ivan@example.com")).thenReturn(true);

        assertThrows(ConflictException.class, () -> authService.register(request));
    }

    @Test
    void loginWithValidCredentialsReturnsToken() {
        LoginRequest request = new LoginRequest("ivan", "secret1");
        User user = new User();
        user.setId(10L);
        user.setUsername("ivan");
        user.setEmail("ivan@example.com");
        user.setPasswordHash("$2b$encoded");
        user.setRole(Role.USER);
        when(userRepository.findByUsernameOrEmail("ivan", "ivan")).thenReturn(java.util.Optional.of(user));
        when(jwtService.generateToken(any(SecurityUser.class))).thenReturn("token-456");

        AuthResponse response = authService.login(request);

        assertEquals("token-456", response.token());
        verify(authenticationManager).authenticate(any());
    }

    @Test
    void loginWithWrongPasswordThrows() {
        LoginRequest request = new LoginRequest("ivan", "wrong");
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(BadCredentialsException.class, () -> authService.login(request));
    }
}
