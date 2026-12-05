package com.soundwave.backend.dto.response;

public record TrackResponse(
        Long id,
        String title,
        Integer trackNumber,
        String genre,
        Integer durationSeconds,
        String audioUrl,
        String coverUrl,
        Long playsCount,
        AlbumSummary album,
        ArtistSummary artist,
        Double averageRating,
        Long reviewsCount
) {
}
