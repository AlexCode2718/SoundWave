package com.soundwave.backend.repository;

import com.soundwave.backend.entity.Genre;
import com.soundwave.backend.entity.Track;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.ArrayList;
import java.util.List;

public interface TrackRepository extends JpaRepository<Track, Long>, JpaSpecificationExecutor<Track> {

    default Page<Track> search(String search, Genre genre, Long albumId, Long artistId, Pageable pageable) {
        return findAll((root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("title")), "%" + search.toLowerCase() + "%"));
            }
            if (genre != null) {
                predicates.add(cb.equal(root.get("genre"), genre));
            }
            if (albumId != null) {
                predicates.add(cb.equal(root.get("album").get("id"), albumId));
            }
            if (artistId != null) {
                predicates.add(cb.equal(root.get("album").get("artist").get("id"), artistId));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        }, pageable);
    }

    List<Track> findByAlbumIdOrderByTrackNumberAsc(Long albumId);

    /** Максимальный номер трека в альбоме (для автономерации новых треков). */
    @Query("SELECT COALESCE(MAX(t.trackNumber), 0) FROM Track t WHERE t.album.id = :albumId")
    int maxTrackNumber(@Param("albumId") Long albumId);

    @Modifying
    @Query("UPDATE Track t SET t.playsCount = t.playsCount + 1 WHERE t.id = :trackId")
    void incrementPlaysCount(@Param("trackId") Long trackId);
}
