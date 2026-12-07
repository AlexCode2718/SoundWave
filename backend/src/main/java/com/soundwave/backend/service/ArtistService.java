package com.soundwave.backend.service;

import com.soundwave.backend.dto.common.PageResponse;
import com.soundwave.backend.dto.request.ArtistRequest;
import com.soundwave.backend.dto.response.ArtistDetailResponse;
import com.soundwave.backend.dto.response.ArtistResponse;

public interface ArtistService {

    PageResponse<ArtistResponse> list(String search, int page, int size, String sort);

    ArtistDetailResponse getById(Long id);

    ArtistResponse create(ArtistRequest request);

    ArtistResponse update(Long id, ArtistRequest request);

    void delete(Long id);
}
