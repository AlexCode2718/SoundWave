package com.soundwave.backend.service.impl;

import com.soundwave.backend.dto.common.PageResponse;
import com.soundwave.backend.dto.request.RoleRequest;
import com.soundwave.backend.dto.request.UpdateProfileRequest;
import com.soundwave.backend.dto.response.HistoryItemResponse;
import com.soundwave.backend.dto.response.UserPublicResponse;
import com.soundwave.backend.dto.response.UserResponse;
import com.soundwave.backend.entity.Role;
import com.soundwave.backend.entity.User;
import com.soundwave.backend.exception.NotFoundException;
import com.soundwave.backend.mapper.Mappers;
import com.soundwave.backend.repository.ListeningHistoryRepository;
import com.soundwave.backend.repository.UserRepository;
import com.soundwave.backend.security.SecurityUser;
import com.soundwave.backend.service.FileStorageService;
import com.soundwave.backend.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final ListeningHistoryRepository listeningHistoryRepository;
    private final FileStorageService fileStorageService;

    @Override
    @Transactional(readOnly = true)
    public UserPublicResponse getPublicProfile(Long id, SecurityUser viewer) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        return Mappers.toUserPublic(user, viewer);
    }

    @Override
    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        if (request.displayName() != null) {
            user.setDisplayName(request.displayName());
        }
        if (request.avatarUrl() != null) {
            String oldAvatarUrl = user.getAvatarUrl();
            user.setAvatarUrl(request.avatarUrl());
            if (oldAvatarUrl != null && !oldAvatarUrl.equals(request.avatarUrl())) {
                fileStorageService.deleteIfUploaded(oldAvatarUrl);
            }
        }
        return Mappers.toUserResponse(userRepository.save(user));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> list(int page, int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by("createdAt").descending());
        return PageResponse.of(userRepository.findAll(pageable), Mappers::toUserResponse);
    }

    @Override
    @Transactional
    public UserResponse changeRole(Long userId, RoleRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        user.setRole(Role.valueOf(request.role()));
        return Mappers.toUserResponse(userRepository.save(user));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<HistoryItemResponse> getHistory(Long userId, int page, int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        var history = listeningHistoryRepository.findByUserIdOrderByListenedAtDesc(userId, pageable);
        return PageResponse.of(history, Mappers::toHistoryItem);
    }
}
