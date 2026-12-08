package com.soundwave.backend.controller;

import com.soundwave.backend.dto.common.PageResponse;
import com.soundwave.backend.dto.request.ReviewRequest;
import com.soundwave.backend.dto.response.ReviewResponse;
import com.soundwave.backend.security.SecurityUser;
import com.soundwave.backend.service.ReviewService;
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
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Отзывы к трекам")
public class ReviewController {

    private final ReviewService reviewService;

    @GetMapping("/tracks/{trackId}/reviews")
    @Operation(summary = "Отзывы трека")
    public PageResponse<ReviewResponse> listByTrack(@PathVariable Long trackId,
                                                    @RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "20") int size) {
        return reviewService.listByTrack(trackId, page, size);
    }

    @PostMapping("/tracks/{trackId}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Оставить отзыв к треку")
    public ReviewResponse create(@AuthenticationPrincipal SecurityUser principal,
                                 @PathVariable Long trackId,
                                 @Valid @RequestBody ReviewRequest request) {
        return reviewService.create(principal.getId(), trackId, request);
    }

    @PutMapping("/reviews/{id}")
    @Operation(summary = "Обновить свой отзыв")
    public ReviewResponse update(@AuthenticationPrincipal SecurityUser principal,
                                 @PathVariable Long id,
                                 @Valid @RequestBody ReviewRequest request) {
        boolean isAdmin = "ADMIN".equals(principal.getRole());
        return reviewService.update(principal.getId(), isAdmin, id, request);
    }

    @DeleteMapping("/reviews/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить отзыв (владелец или ADMIN)")
    public void delete(@AuthenticationPrincipal SecurityUser principal, @PathVariable Long id) {
        boolean isAdmin = "ADMIN".equals(principal.getRole());
        reviewService.delete(principal.getId(), isAdmin, id);
    }
}
