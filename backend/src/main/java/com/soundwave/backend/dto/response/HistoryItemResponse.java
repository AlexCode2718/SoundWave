package com.soundwave.backend.dto.response;

import java.time.OffsetDateTime;

public record HistoryItemResponse(
        Long id,
        OffsetDateTime listenedAt,
        Long trackId,
        String title,
        AlbumSummary album,
        ArtistSummary artist
) {
}
