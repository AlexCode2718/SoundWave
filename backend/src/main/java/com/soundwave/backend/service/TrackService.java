package com.soundwave.backend.service;

import com.soundwave.backend.dto.common.PageResponse;
import com.soundwave.backend.dto.request.TrackRequest;
import com.soundwave.backend.dto.response.TrackResponse;
import com.soundwave.backend.entity.Genre;

import java.util.List;

public interface TrackService {

    PageResponse<TrackResponse> list(String search, Genre genre, Long albumId, Long artistId,
                                     int page, int size, String sort);

    TrackResponse getById(Long id);

    List<TrackResponse> top();

    void play(Long userId, Long trackId);

    TrackResponse create(TrackRequest request);

    TrackResponse update(Long id, TrackRequest request);

    void delete(Long id);
}
