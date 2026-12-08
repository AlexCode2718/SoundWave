package com.soundwave.backend.controller;

import com.soundwave.backend.dto.common.PageResponse;
import com.soundwave.backend.dto.request.TrackRequest;
import com.soundwave.backend.dto.response.TrackResponse;
import com.soundwave.backend.entity.Genre;
import com.soundwave.backend.security.SecurityUser;
import com.soundwave.backend.service.TrackService;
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

import java.util.List;

@RestController
@RequestMapping("/api/v1/tracks")
@RequiredArgsConstructor
@Tag(name = "Треки")
public class TrackController {

    private final TrackService trackService;

    @GetMapping
    @Operation(summary = "Список треков с поиском и фильтрами")
    public PageResponse<TrackResponse> list(@RequestParam(required = false) String search,
                                            @RequestParam(required = false) Genre genre,
                                            @RequestParam(required = false) Long albumId,
                                            @RequestParam(required = false) Long artistId,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int size,
                                            @RequestParam(required = false) String sort) {
        return trackService.list(search, genre, albumId, artistId, page, size, sort);
    }

    @GetMapping("/top")
    @Operation(summary = "Топ-20 треков по числу прослушиваний")
    public List<TrackResponse> top() {
        return trackService.top();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Детали трека")
    public TrackResponse getById(@PathVariable Long id) {
        return trackService.getById(id);
    }

    @PostMapping("/{id}/play")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Зафиксировать прослушивание трека")
    public void play(@PathVariable Long id, @AuthenticationPrincipal SecurityUser principal) {
        trackService.play(principal.getId(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать трек (ADMIN)")
    public TrackResponse create(@Valid @RequestBody TrackRequest request) {
        return trackService.create(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Обновить трек (ADMIN)")
    public TrackResponse update(@PathVariable Long id, @Valid @RequestBody TrackRequest request) {
        return trackService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить трек (ADMIN)")
    public void delete(@PathVariable Long id) {
        trackService.delete(id);
    }
}
