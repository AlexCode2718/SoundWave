package com.soundwave.backend.repository;

import com.soundwave.backend.entity.Album;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.ArrayList;
import java.util.List;

public interface AlbumRepository extends JpaRepository<Album, Long>, JpaSpecificationExecutor<Album> {

    default Page<Album> search(String search, Long artistId, Pageable pageable) {
        return findAll((root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("title")), "%" + search.toLowerCase() + "%"));
            }
            if (artistId != null) {
                predicates.add(cb.equal(root.get("artist").get("id"), artistId));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        }, pageable);
    }

    List<Album> findByArtistIdOrderByReleaseDateDesc(Long artistId);
}
