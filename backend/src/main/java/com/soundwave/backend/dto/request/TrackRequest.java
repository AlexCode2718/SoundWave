package com.soundwave.backend.dto.request;

import com.soundwave.backend.entity.Genre;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record TrackRequest(
        @NotBlank
        @Size(max = 200)
        String title,

        @NotNull
        Long albumId,

        @Positive
        Integer trackNumber,

        Genre genre,

        @NotNull
        @Positive
        Integer durationSeconds,

        @NotBlank
        @Size(max = 500)
        String audioUrl,

        @Size(max = 500)
        String coverUrl
) {
}
