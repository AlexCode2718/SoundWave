package com.soundwave.backend.service;

import com.soundwave.backend.dto.common.PageResponse;
import com.soundwave.backend.dto.request.PlaylistRequest;
import com.soundwave.backend.dto.response.PlaylistDetailResponse;
import com.soundwave.backend.dto.response.PlaylistResponse;
import com.soundwave.backend.entity.User;

public interface PlaylistService {

    PageResponse<PlaylistResponse> list(User currentUser, Boolean mine, String search, int page, int size);

    PlaylistResponse create(User currentUser, PlaylistRequest request);

    PlaylistDetailResponse getById(User currentUser, Long id);

    PlaylistResponse update(User currentUser, Long id, PlaylistRequest request);

    void delete(User currentUser, Long id);

    void addTrack(User currentUser, Long playlistId, Long trackId);

    void removeTrack(User currentUser, Long playlistId, Long trackId);
}
