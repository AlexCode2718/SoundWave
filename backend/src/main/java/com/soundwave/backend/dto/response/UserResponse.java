package com.soundwave.backend.dto.response;

import java.time.OffsetDateTime;

public record UserResponse(
        Long id,
        String username,
        String email,
        String displayName,
        String avatarUrl,
        String role,
        OffsetDateTime createdAt
) {
}
