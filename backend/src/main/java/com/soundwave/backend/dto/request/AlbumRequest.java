package com.soundwave.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record AlbumRequest(
        @NotBlank
        @Size(max = 200)
        String title,

        @NotNull
        Long artistId,

        LocalDate releaseDate,

        @Size(max = 500)
        String coverUrl
) {
}
