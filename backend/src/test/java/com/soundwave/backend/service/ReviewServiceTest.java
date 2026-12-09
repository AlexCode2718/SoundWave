package com.soundwave.backend.service;

import com.soundwave.backend.dto.request.ReviewRequest;
import com.soundwave.backend.dto.response.ReviewResponse;
import com.soundwave.backend.entity.Review;
import com.soundwave.backend.entity.Track;
import com.soundwave.backend.entity.User;
import com.soundwave.backend.exception.ConflictException;
import com.soundwave.backend.exception.NotFoundException;
import com.soundwave.backend.repository.ReviewRepository;
import com.soundwave.backend.repository.TrackRepository;
import com.soundwave.backend.repository.UserRepository;
import com.soundwave.backend.service.impl.ReviewServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private TrackRepository trackRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ReviewServiceImpl reviewService;

    private User user(Long id, String username) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        return user;
    }

    @Test
    void createReviewSaves() {
        Track track = new Track();
        track.setId(5L);
        User author = user(2L, "user");
        when(trackRepository.findById(5L)).thenReturn(Optional.of(track));
        when(userRepository.findById(2L)).thenReturn(Optional.of(author));
        when(reviewRepository.existsByUserIdAndTrackId(2L, 5L)).thenReturn(false);
        when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> {
            Review saved = invocation.getArgument(0);
            saved.setId(50L);
            return saved;
        });

        ReviewResponse response = reviewService.create(2L, 5L, new ReviewRequest(5, "Отлично!"));

        assertEquals(50L, response.id());
        assertEquals(5, response.rating());
        assertEquals("user", response.author().username());
    }

    @Test
    void duplicateReviewConflicts() {
        Track track = new Track();
        track.setId(5L);
        when(trackRepository.findById(5L)).thenReturn(Optional.of(track));
        when(userRepository.findById(2L)).thenReturn(Optional.of(user(2L, "user")));
        when(reviewRepository.existsByUserIdAndTrackId(2L, 5L)).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> reviewService.create(2L, 5L, new ReviewRequest(4, null)));
    }

    @Test
    void updateByNonOwnerDenied() {
        Review review = new Review();
        review.setId(50L);
        review.setUser(user(2L, "user"));
        review.setRating(4);
        when(reviewRepository.findById(50L)).thenReturn(Optional.of(review));

        assertThrows(AccessDeniedException.class,
                () -> reviewService.update(3L, false, 50L, new ReviewRequest(1, null)));
    }

    @Test
    void deleteByNonOwnerNonAdminDenied() {
        Review review = new Review();
        review.setId(50L);
        review.setUser(user(2L, "user"));
        when(reviewRepository.findById(50L)).thenReturn(Optional.of(review));

        assertThrows(AccessDeniedException.class, () -> reviewService.delete(3L, false, 50L));
    }

    @Test
    void deleteByAdminAllowed() {
        Review review = new Review();
        review.setId(50L);
        review.setUser(user(2L, "user"));
        when(reviewRepository.findById(50L)).thenReturn(Optional.of(review));

        reviewService.delete(1L, true, 50L);

        verify(reviewRepository).delete(review);
    }

    @Test
    void missingReviewThrows() {
        when(reviewRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> reviewService.delete(1L, true, 99L));
    }
}
