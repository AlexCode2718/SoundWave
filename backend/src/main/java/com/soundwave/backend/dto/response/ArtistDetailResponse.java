package com.soundwave.backend.dto.response;

import java.time.OffsetDateTime;
import java.util.List;

public record ArtistDetailResponse(
        Long id,
        String name,
        String biography,
        String country,
        String avatarUrl,
        OffsetDateTime createdAt,
        List<AlbumResponse> albums
) {
}
