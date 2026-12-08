package com.soundwave.backend.controller;

import com.soundwave.backend.dto.common.PageResponse;
import com.soundwave.backend.dto.request.ArtistRequest;
import com.soundwave.backend.dto.response.ArtistDetailResponse;
import com.soundwave.backend.dto.response.ArtistResponse;
import com.soundwave.backend.service.ArtistService;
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
@RequestMapping("/api/v1/artists")
@RequiredArgsConstructor
@Tag(name = "Исполнители")
public class ArtistController {

    private final ArtistService artistService;

    @GetMapping
    @Operation(summary = "Список исполнителей с поиском")
    public PageResponse<ArtistResponse> list(@RequestParam(required = false) String search,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size,
                                             @RequestParam(required = false) String sort) {
        return artistService.list(search, page, size, sort);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Исполнитель и его альбомы")
    public ArtistDetailResponse getById(@PathVariable Long id) {
        return artistService.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать исполнителя (ADMIN)")
    public ArtistResponse create(@Valid @RequestBody ArtistRequest request) {
        return artistService.create(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Обновить исполнителя (ADMIN)")
    public ArtistResponse update(@PathVariable Long id, @Valid @RequestBody ArtistRequest request) {
        return artistService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить исполнителя (ADMIN)")
    public void delete(@PathVariable Long id) {
        artistService.delete(id);
    }
}
