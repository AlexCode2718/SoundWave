package com.soundwave.backend.controller;

import com.soundwave.backend.dto.common.PageResponse;
import com.soundwave.backend.dto.request.PlaylistRequest;
import com.soundwave.backend.dto.response.PlaylistDetailResponse;
import com.soundwave.backend.dto.response.PlaylistResponse;
import com.soundwave.backend.entity.User;
import com.soundwave.backend.repository.UserRepository;
import com.soundwave.backend.security.SecurityUser;
import com.soundwave.backend.service.PlaylistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/playlists")
@RequiredArgsConstructor
@Tag(name = "Плейлисты")
public class PlaylistController {

    private final PlaylistService playlistService;
    private final UserRepository userRepository;

    @GetMapping
    @Operation(summary = "Свои плейлисты и публичные чужие")
    public PageResponse<PlaylistResponse> list(@AuthenticationPrincipal SecurityUser principal,
                                               @RequestParam(required = false) Boolean mine,
                                               @RequestParam(required = false) String search,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "20") int size) {
        return playlistService.list(currentUser(principal), mine, search, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать плейлист")
    public PlaylistResponse create(@AuthenticationPrincipal SecurityUser principal,
                                   @Valid @RequestBody PlaylistRequest request) {
        return playlistService.create(currentUser(principal), request);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Плейлист с треками")
    public PlaylistDetailResponse getById(@AuthenticationPrincipal SecurityUser principal,
                                          @PathVariable Long id) {
        return playlistService.getById(currentUser(principal), id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Обновить плейлист (владелец)")
    public PlaylistResponse update(@AuthenticationPrincipal SecurityUser principal,
                                   @PathVariable Long id,
                                   @Valid @RequestBody PlaylistRequest request) {
        return playlistService.update(currentUser(principal), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить плейлист (владелец)")
    public void delete(@AuthenticationPrincipal SecurityUser principal, @PathVariable Long id) {
        playlistService.delete(currentUser(principal), id);
    }

    @PostMapping("/{id}/tracks/{trackId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Добавить трек в плейлист (владелец)")
    public void addTrack(@AuthenticationPrincipal SecurityUser principal,
                         @PathVariable Long id,
                         @PathVariable Long trackId) {
        playlistService.addTrack(currentUser(principal), id, trackId);
    }

    @DeleteMapping("/{id}/tracks/{trackId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Убрать трек из плейлиста (владелец)")
    public void removeTrack(@AuthenticationPrincipal SecurityUser principal,
                            @PathVariable Long id,
                            @PathVariable Long trackId) {
        playlistService.removeTrack(currentUser(principal), id, trackId);
    }

    private User currentUser(SecurityUser principal) {
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new IllegalStateException("Пользователь аутентификации не найден"));
    }
}
