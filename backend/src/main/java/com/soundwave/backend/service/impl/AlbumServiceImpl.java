package com.soundwave.backend.service.impl;

import com.soundwave.backend.dto.common.PageResponse;
import com.soundwave.backend.dto.request.AlbumRequest;
import com.soundwave.backend.dto.response.AlbumDetailResponse;
import com.soundwave.backend.dto.response.AlbumResponse;
import com.soundwave.backend.entity.Album;
import com.soundwave.backend.entity.Artist;
import com.soundwave.backend.exception.NotFoundException;
import com.soundwave.backend.mapper.Mappers;
import com.soundwave.backend.repository.AlbumRepository;
import com.soundwave.backend.repository.ArtistRepository;
import com.soundwave.backend.repository.ReviewRepository;
import com.soundwave.backend.repository.TrackRepository;
import com.soundwave.backend.service.AlbumService;
import com.soundwave.backend.service.FileStorageService;
import com.soundwave.backend.util.Pages;
import com.soundwave.backend.util.Sorts;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

import static java.util.stream.Collectors.toMap;

@Service
@RequiredArgsConstructor
public class AlbumServiceImpl implements AlbumService {

    private final AlbumRepository albumRepository;
    private final ArtistRepository artistRepository;
    private final TrackRepository trackRepository;
    private final ReviewRepository reviewRepository;
    private final FileStorageService fileStorageService;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AlbumResponse> list(String search, Long artistId, int page, int size, String sort) {
        var pageable = Pages.of(page, size, Sorts.toSort(sort, "releaseDate"));
        return PageResponse.of(albumRepository.search(search, artistId, pageable), Mappers::toAlbumResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public AlbumDetailResponse getById(Long id) {
        Album album = albumRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Альбом не найден"));
        List<Long> trackIds = album.getTracks().stream().map(t -> t.getId()).toList();
        Map<Long, Mappers.RatingStats> stats = loadRatingStats(trackIds);
        var tracks = trackRepository.findByAlbumIdOrderByTrackNumberAsc(id);
        return Mappers.toAlbumDetail(album, tracks, stats);
    }

    @Override
    @Transactional
    public AlbumResponse create(AlbumRequest request) {
        Artist artist = artistRepository.findById(request.artistId())
                .orElseThrow(() -> new NotFoundException("Исполнитель не найден"));
        Album album = new Album();
        applyRequest(album, request, artist);
        return Mappers.toAlbumResponse(albumRepository.save(album));
    }

    @Override
    @Transactional
    public AlbumResponse update(Long id, AlbumRequest request) {
        Album album = albumRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Альбом не найден"));
        Artist artist = artistRepository.findById(request.artistId())
                .orElseThrow(() -> new NotFoundException("Исполнитель не найден"));
        String oldCoverUrl = album.getCoverUrl();
        applyRequest(album, request, artist);
        Album saved = albumRepository.save(album);
        if (oldCoverUrl != null && !oldCoverUrl.equals(saved.getCoverUrl())) {
            fileStorageService.deleteIfUploaded(oldCoverUrl);
        }
        return Mappers.toAlbumResponse(saved);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Album album = albumRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Альбом не найден"));
        fileStorageService.deleteIfUploaded(album.getCoverUrl());
        albumRepository.delete(album);
    }

    private void applyRequest(Album album, AlbumRequest request, Artist artist) {
        album.setTitle(request.title());
        album.setArtist(artist);
        album.setReleaseDate(request.releaseDate());
        album.setCoverUrl(request.coverUrl());
    }

    private Map<Long, Mappers.RatingStats> loadRatingStats(List<Long> trackIds) {
        if (trackIds.isEmpty()) {
            return Map.of();
        }
        return reviewRepository.findRatingStats(trackIds).stream()
                .collect(toMap(ReviewRepository.TrackRatingStats::getTrackId,
                        s -> new Mappers.RatingStats(s.getAvgRating(), s.getReviewsCount())));
    }
}
