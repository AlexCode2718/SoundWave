package com.soundwave.backend.dto.response;

import java.time.OffsetDateTime;

public record ArtistResponse(
        Long id,
        String name,
        String biography,
        String country,
        String avatarUrl,
        OffsetDateTime createdAt
) {
}
