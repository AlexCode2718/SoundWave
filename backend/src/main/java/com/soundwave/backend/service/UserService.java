package com.soundwave.backend.service;

import com.soundwave.backend.dto.common.PageResponse;
import com.soundwave.backend.dto.request.RoleRequest;
import com.soundwave.backend.dto.request.UpdateProfileRequest;
import com.soundwave.backend.dto.response.HistoryItemResponse;
import com.soundwave.backend.dto.response.UserPublicResponse;
import com.soundwave.backend.dto.response.UserResponse;
import com.soundwave.backend.security.SecurityUser;

public interface UserService {

    UserPublicResponse getPublicProfile(Long id, SecurityUser viewer);

    UserResponse updateProfile(Long userId, UpdateProfileRequest request);

    PageResponse<UserResponse> list(int page, int size);

    UserResponse changeRole(Long userId, RoleRequest request);

    PageResponse<HistoryItemResponse> getHistory(Long userId, int page, int size);
}
