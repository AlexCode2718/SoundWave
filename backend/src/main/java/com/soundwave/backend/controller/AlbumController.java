package com.soundwave.backend.controller;

import com.soundwave.backend.dto.common.PageResponse;
import com.soundwave.backend.dto.request.AlbumRequest;
import com.soundwave.backend.dto.response.AlbumDetailResponse;
import com.soundwave.backend.dto.response.AlbumResponse;
import com.soundwave.backend.service.AlbumService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
@RequestMapping("/api/v1/albums")
@RequiredArgsConstructor
@Tag(name = "Альбомы")
public class AlbumController {

    private final AlbumService albumService;

    @GetMapping
    @Operation(summary = "Список альбомов с поиском и фильтром по исполнителю")
    public PageResponse<AlbumResponse> list(@RequestParam(required = false) String search,
                                            @RequestParam(required = false) Long artistId,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int size,
                                            @RequestParam(required = false) String sort) {
        return albumService.list(search, artistId, page, size, sort);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Альбом с треками")
    public AlbumDetailResponse getById(@PathVariable Long id) {
        return albumService.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать альбом (ADMIN)")
    public AlbumResponse create(@Valid @RequestBody AlbumRequest request) {
        return albumService.create(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Обновить альбом (ADMIN)")
    public AlbumResponse update(@PathVariable Long id, @Valid @RequestBody AlbumRequest request) {
        return albumService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить альбом (ADMIN)")
    public void delete(@PathVariable Long id) {
        albumService.delete(id);
    }
}
