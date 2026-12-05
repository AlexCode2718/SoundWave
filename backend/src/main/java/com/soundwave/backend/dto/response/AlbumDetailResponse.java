package com.soundwave.backend.dto.response;

import java.time.LocalDate;
import java.util.List;

public record AlbumDetailResponse(
        Long id,
        String title,
        LocalDate releaseDate,
        String coverUrl,
        ArtistSummary artist,
        List<TrackResponse> tracks
) {
}
