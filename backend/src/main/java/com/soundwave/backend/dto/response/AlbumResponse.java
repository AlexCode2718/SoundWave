package com.soundwave.backend.dto.response;

import java.time.LocalDate;

public record AlbumResponse(
        Long id,
        String title,
        LocalDate releaseDate,
        String coverUrl,
        ArtistSummary artist
) {
}
