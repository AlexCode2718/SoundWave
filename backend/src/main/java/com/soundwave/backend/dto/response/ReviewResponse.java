package com.soundwave.backend.dto.response;

import java.time.OffsetDateTime;

public record ReviewResponse(
        Long id,
        Integer rating,
        String comment,
        UserSummary author,
        OffsetDateTime createdAt
) {
}
