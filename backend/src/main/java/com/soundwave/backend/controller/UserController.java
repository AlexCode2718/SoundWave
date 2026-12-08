package com.soundwave.backend.controller;

import com.soundwave.backend.dto.common.PageResponse;
import com.soundwave.backend.dto.request.RoleRequest;
import com.soundwave.backend.dto.request.UpdateProfileRequest;
import com.soundwave.backend.dto.response.HistoryItemResponse;
import com.soundwave.backend.dto.response.UserPublicResponse;
import com.soundwave.backend.dto.response.UserResponse;
import com.soundwave.backend.security.SecurityUser;
import com.soundwave.backend.service.UserService;
import com.soundwave.backend.util.Pages;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "Пользователи")
public class UserController {

    private final UserService userService;

    @GetMapping("/{id}")
    @Operation(summary = "Публичный профиль пользователя")
    public UserPublicResponse getProfile(@PathVariable Long id,
                                         @AuthenticationPrincipal SecurityUser principal) {
        return userService.getPublicProfile(id, principal);
    }

    @PutMapping("/me")
    @Operation(summary = "Обновить свой профиль")
    public UserResponse updateProfile(@AuthenticationPrincipal SecurityUser principal,
                                      @Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateProfile(principal.getId(), request);
    }

    @GetMapping("/me/history")
    @Operation(summary = "История прослушиваний текущего пользователя")
    public PageResponse<HistoryItemResponse> history(@AuthenticationPrincipal SecurityUser principal,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "20") int size) {
        return userService.getHistory(principal.getId(), page, size);
    }

    @GetMapping
    @Operation(summary = "Список пользователей (ADMIN)")
    public PageResponse<UserResponse> list(@RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return userService.list(page, size);
    }

    @PatchMapping("/{id}/role")
    @Operation(summary = "Сменить роль пользователя (ADMIN)")
    public UserResponse changeRole(@PathVariable Long id, @Valid @RequestBody RoleRequest request) {
        return userService.changeRole(id, request);
    }
}
