package com.soundwave.backend.repository;

import com.soundwave.backend.entity.Playlist;
import com.soundwave.backend.entity.User;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.ArrayList;
import java.util.List;

public interface PlaylistRepository extends JpaRepository<Playlist, Long>, JpaSpecificationExecutor<Playlist> {

    default Page<Playlist> search(Boolean mine, String search, User currentUser, Pageable pageable) {
        return findAll((root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (Boolean.TRUE.equals(mine)) {
                predicates.add(cb.equal(root.get("user"), currentUser));
            } else {
                predicates.add(cb.or(
                        cb.equal(root.get("user"), currentUser),
                        cb.equal(root.get("isPublic"), true)
                ));
            }
            if (search != null && !search.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("title")), "%" + search.toLowerCase() + "%"));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        }, pageable);
    }
}
