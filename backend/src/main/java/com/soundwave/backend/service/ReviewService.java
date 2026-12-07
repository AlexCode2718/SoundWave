package com.soundwave.backend.service;

import com.soundwave.backend.dto.common.PageResponse;
import com.soundwave.backend.dto.request.ReviewRequest;
import com.soundwave.backend.dto.response.ReviewResponse;

public interface ReviewService {

    PageResponse<ReviewResponse> listByTrack(Long trackId, int page, int size);

    ReviewResponse create(Long userId, Long trackId, ReviewRequest request);

    ReviewResponse update(Long userId, boolean isAdmin, Long reviewId, ReviewRequest request);

    void delete(Long userId, boolean isAdmin, Long reviewId);
}
