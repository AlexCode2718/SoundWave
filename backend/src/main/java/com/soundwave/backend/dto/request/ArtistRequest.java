package com.soundwave.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ArtistRequest(
        @NotBlank
        @Size(max = 200)
        String name,

        String biography,

        @Size(max = 100)
        String country,

        @Size(max = 500)
        String avatarUrl
) {
}
