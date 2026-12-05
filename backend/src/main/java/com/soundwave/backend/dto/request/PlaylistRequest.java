package com.soundwave.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PlaylistRequest(
        @NotBlank
        @Size(max = 200)
        String title,

        String description,

        Boolean isPublic,

        @Size(max = 500)
        String coverUrl
) {
}
