package com.soundwave.backend.dto.response;

import java.time.OffsetDateTime;

public record PlaylistResponse(
        Long id,
        String title,
        String description,
        Boolean isPublic,
        String coverUrl,
        UserSummary owner,
        Long tracksCount,
        OffsetDateTime createdAt
) {
}
