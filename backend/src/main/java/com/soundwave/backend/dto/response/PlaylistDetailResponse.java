package com.soundwave.backend.dto.response;

import java.time.OffsetDateTime;
import java.util.List;

public record PlaylistDetailResponse(
        Long id,
        String title,
        String description,
        Boolean isPublic,
        String coverUrl,
        UserSummary owner,
        OffsetDateTime createdAt,
        List<PlaylistTrackResponse> tracks
) {
}
