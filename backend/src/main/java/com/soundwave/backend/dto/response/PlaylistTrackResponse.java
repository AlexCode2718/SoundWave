package com.soundwave.backend.dto.response;

public record PlaylistTrackResponse(
        Long trackId,
        String title,
        Integer durationSeconds,
        String audioUrl,
        String coverUrl,
        String genre,
        Integer position,
        AlbumSummary album,
        ArtistSummary artist
) {
}
