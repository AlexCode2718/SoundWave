package com.soundwave.backend.service.impl;

import com.soundwave.backend.dto.common.PageResponse;
import com.soundwave.backend.dto.request.ReviewRequest;
import com.soundwave.backend.dto.response.ReviewResponse;
import com.soundwave.backend.entity.Review;
import com.soundwave.backend.entity.Track;
import com.soundwave.backend.entity.User;
import com.soundwave.backend.exception.ConflictException;
import com.soundwave.backend.exception.NotFoundException;
import com.soundwave.backend.mapper.Mappers;
import com.soundwave.backend.repository.ReviewRepository;
import com.soundwave.backend.repository.TrackRepository;
import com.soundwave.backend.repository.UserRepository;
import com.soundwave.backend.service.ReviewService;
import com.soundwave.backend.util.Pages;
import com.soundwave.backend.util.Sorts;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;
    private final TrackRepository trackRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> listByTrack(Long trackId, int page, int size) {
        if (!trackRepository.existsById(trackId)) {
            throw new NotFoundException("Трек не найден");
        }
        var pageable = Pages.of(page, size, Sorts.toSort(null, "createdAt"));
        var result = reviewRepository.findByTrackIdOrderByCreatedAtDesc(trackId, pageable);
        return PageResponse.of(result, Mappers::toReviewResponse);
    }

    @Override
    @Transactional
    public ReviewResponse create(Long userId, Long trackId, ReviewRequest request) {
        Track track = trackRepository.findById(trackId)
                .orElseThrow(() -> new NotFoundException("Трек не найден"));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        if (reviewRepository.existsByUserIdAndTrackId(userId, trackId)) {
            throw new ConflictException("Вы уже оставляли отзыв к этому треку");
        }
        Review review = new Review();
        review.setUser(user);
        review.setTrack(track);
        review.setRating(request.rating());
        review.setComment(request.comment());
        return Mappers.toReviewResponse(reviewRepository.save(review));
    }

    @Override
    @Transactional
    public ReviewResponse update(Long userId, boolean isAdmin, Long reviewId, ReviewRequest request) {
        Review review = requireReview(reviewId);
        checkOwnerOrAdmin(review, userId, isAdmin);
        review.setRating(request.rating());
        review.setComment(request.comment());
        return Mappers.toReviewResponse(reviewRepository.save(review));
    }

    @Override
    @Transactional
    public void delete(Long userId, boolean isAdmin, Long reviewId) {
        Review review = requireReview(reviewId);
        checkOwnerOrAdmin(review, userId, isAdmin);
        reviewRepository.delete(review);
    }

    private Review requireReview(Long reviewId) {
        return reviewRepository.findById(reviewId)
                .orElseThrow(() -> new NotFoundException("Отзыв не найден"));
    }

    private void checkOwnerOrAdmin(Review review, Long userId, boolean isAdmin) {
        if (!isAdmin && !review.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Отзыв принадлежит другому пользователю");
        }
    }
}
