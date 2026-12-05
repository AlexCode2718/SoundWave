package com.soundwave.backend.repository;

import com.soundwave.backend.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    Page<Review> findByTrackIdOrderByCreatedAtDesc(Long trackId, Pageable pageable);

    boolean existsByUserIdAndTrackId(Long userId, Long trackId);

    Optional<Review> findByUserIdAndTrackId(Long userId, Long trackId);

    @Query("SELECT COUNT(r) FROM Review r WHERE r.track.id = :trackId")
    long countByTrackId(@Param("trackId") Long trackId);

    interface TrackRatingStats {
        Long getTrackId();

        Double getAvgRating();

        Long getReviewsCount();
    }

    @Query("SELECT r.track.id AS trackId, AVG(r.rating) AS avgRating, COUNT(r) AS reviewsCount " +
            "FROM Review r WHERE r.track.id IN :trackIds GROUP BY r.track.id")
    List<TrackRatingStats> findRatingStats(@Param("trackIds") List<Long> trackIds);
}
