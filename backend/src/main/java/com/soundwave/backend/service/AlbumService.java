package com.soundwave.backend.service;

import com.soundwave.backend.dto.common.PageResponse;
import com.soundwave.backend.dto.request.AlbumRequest;
import com.soundwave.backend.dto.response.AlbumDetailResponse;
import com.soundwave.backend.dto.response.AlbumResponse;

public interface AlbumService {

    PageResponse<AlbumResponse> list(String search, Long artistId, int page, int size, String sort);

    AlbumDetailResponse getById(Long id);

    AlbumResponse create(AlbumRequest request);

    AlbumResponse update(Long id, AlbumRequest request);

    void delete(Long id);
}
