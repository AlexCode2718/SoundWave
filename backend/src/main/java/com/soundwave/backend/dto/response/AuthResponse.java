package com.soundwave.backend.dto.response;

public record AuthResponse(String token, UserResponse user) {
}
