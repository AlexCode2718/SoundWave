package com.soundwave.backend.service.impl;

import com.soundwave.backend.dto.common.PageResponse;
import com.soundwave.backend.dto.request.TrackRequest;
import com.soundwave.backend.dto.response.TrackResponse;
import com.soundwave.backend.entity.Album;
import com.soundwave.backend.entity.Genre;
import com.soundwave.backend.entity.ListeningHistory;
import com.soundwave.backend.entity.Track;
import com.soundwave.backend.entity.User;
import com.soundwave.backend.exception.NotFoundException;
import com.soundwave.backend.mapper.Mappers;
import com.soundwave.backend.repository.AlbumRepository;
import com.soundwave.backend.repository.ListeningHistoryRepository;
import com.soundwave.backend.repository.ReviewRepository;
import com.soundwave.backend.repository.TrackRepository;
import com.soundwave.backend.repository.UserRepository;
import com.soundwave.backend.service.FileStorageService;
import com.soundwave.backend.service.TrackService;
import com.soundwave.backend.util.Pages;
import com.soundwave.backend.util.Sorts;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import static java.util.stream.Collectors.toMap;

@Service
@RequiredArgsConstructor
public class TrackServiceImpl implements TrackService {

    private static final int TOP_LIMIT = 20;

    private final TrackRepository trackRepository;
    private final AlbumRepository albumRepository;
    private final UserRepository userRepository;
    private final ListeningHistoryRepository listeningHistoryRepository;
    private final ReviewRepository reviewRepository;
    private final FileStorageService fileStorageService;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TrackResponse> list(String search, Genre genre, Long albumId, Long artistId,
                                            int page, int size, String sort) {
        var pageable = Pages.of(page, size, Sorts.toSort(sort, "title"));
        var result = trackRepository.search(search, genre, albumId, artistId, pageable);
        Map<Long, Mappers.RatingStats> stats = loadRatingStats(
                result.getContent().stream().map(Track::getId).toList());
        return PageResponse.of(result, track -> Mappers.toTrackResponse(track, stats.get(track.getId())));
    }

    @Override
    @Transactional(readOnly = true)
    public TrackResponse getById(Long id) {
        Track track = trackRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Трек не найден"));
        return Mappers.toTrackResponse(track, loadRatingStats(List.of(id)).get(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrackResponse> top() {
        var pageable = PageRequest.of(0, TOP_LIMIT, Sort.by(Sort.Direction.DESC, "playsCount"));
        var tracks = trackRepository.findAll(pageable).getContent();
        Map<Long, Mappers.RatingStats> stats = loadRatingStats(
                tracks.stream().map(Track::getId).toList());
        return tracks.stream()
                .map(track -> Mappers.toTrackResponse(track, stats.get(track.getId())))
                .toList();
    }

    @Override
    @Transactional
    public void play(Long userId, Long trackId) {
        Track track = trackRepository.findById(trackId)
                .orElseThrow(() -> new NotFoundException("Трек не найден"));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        ListeningHistory history = new ListeningHistory();
        history.setUser(user);
        history.setTrack(track);
        history.setListenedAt(OffsetDateTime.now());
        listeningHistoryRepository.save(history);
        trackRepository.incrementPlaysCount(trackId);
    }

    @Override
    @Transactional
    public TrackResponse create(TrackRequest request) {
        Album album = albumRepository.findById(request.albumId())
                .orElseThrow(() -> new NotFoundException("Альбом не найден"));
        Track track = new Track();
        int nextNumber = trackRepository.maxTrackNumber(album.getId()) + 1;
        applyRequest(track, request, album, nextNumber);
        return Mappers.toTrackResponse(trackRepository.save(track), null);
    }

    @Override
    @Transactional
    public TrackResponse update(Long id, TrackRequest request) {
        Track track = trackRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Трек не найден"));
        Album album = albumRepository.findById(request.albumId())
                .orElseThrow(() -> new NotFoundException("Альбом не найден"));
        String oldAudioUrl = track.getAudioUrl();
        String oldCoverUrl = track.getCoverUrl();
        Integer previousNumber = track.getTrackNumber();
        applyRequest(track, request, album, previousNumber);
        Track saved = trackRepository.save(track);
        deleteReplacedFile(oldAudioUrl, saved.getAudioUrl());
        deleteReplacedFile(oldCoverUrl, saved.getCoverUrl());
        return Mappers.toTrackResponse(saved, null);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Track track = trackRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Трек не найден"));
        fileStorageService.deleteIfUploaded(track.getAudioUrl());
        fileStorageService.deleteIfUploaded(track.getCoverUrl());
        trackRepository.delete(track);
    }

    private void applyRequest(Track track, TrackRequest request, Album album,
                              Integer defaultTrackNumber) {
        track.setTitle(request.title());
        track.setAlbum(album);
        // Номер трека в форме не запрашивается: при создании проставляется
        // следующий по счёту в альбоме, при редактировании сохраняется прежний
        track.setTrackNumber(request.trackNumber() != null ? request.trackNumber()
                : defaultTrackNumber);
        track.setGenre(request.genre() != null ? request.genre() : Genre.OTHER);
        track.setDurationSeconds(request.durationSeconds());
        track.setAudioUrl(request.audioUrl());
        track.setCoverUrl(request.coverUrl());
    }

    /** Удаляет с диска старый загруженный файл, если он был заменён на другой. */
    private void deleteReplacedFile(String oldUrl, String newUrl) {
        if (oldUrl != null && !oldUrl.equals(newUrl)) {
            fileStorageService.deleteIfUploaded(oldUrl);
        }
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
