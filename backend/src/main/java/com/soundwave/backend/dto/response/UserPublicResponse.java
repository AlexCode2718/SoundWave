package com.soundwave.backend.dto.response;

import java.time.OffsetDateTime;

/** Публичный профиль: роль видна только владельцу и админу. */
public record UserPublicResponse(
        Long id,
        String username,
        String displayName,
        String avatarUrl,
        OffsetDateTime createdAt,
        String role
) {
}
