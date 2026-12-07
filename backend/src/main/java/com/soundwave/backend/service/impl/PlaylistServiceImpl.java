package com.soundwave.backend.service.impl;

import com.soundwave.backend.dto.common.PageResponse;
import com.soundwave.backend.dto.request.PlaylistRequest;
import com.soundwave.backend.dto.response.PlaylistDetailResponse;
import com.soundwave.backend.dto.response.PlaylistResponse;
import com.soundwave.backend.entity.Playlist;
import com.soundwave.backend.entity.PlaylistTrack;
import com.soundwave.backend.entity.Track;
import com.soundwave.backend.entity.User;
import com.soundwave.backend.exception.ConflictException;
import com.soundwave.backend.exception.NotFoundException;
import com.soundwave.backend.mapper.Mappers;
import com.soundwave.backend.repository.PlaylistRepository;
import com.soundwave.backend.repository.PlaylistTrackRepository;
import com.soundwave.backend.repository.TrackRepository;
import com.soundwave.backend.service.FileStorageService;
import com.soundwave.backend.service.PlaylistService;
import com.soundwave.backend.util.Pages;
import com.soundwave.backend.util.Sorts;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PlaylistServiceImpl implements PlaylistService {

    private final PlaylistRepository playlistRepository;
    private final PlaylistTrackRepository playlistTrackRepository;
    private final TrackRepository trackRepository;
    private final FileStorageService fileStorageService;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PlaylistResponse> list(User currentUser, Boolean mine, String search, int page, int size) {
        var pageable = Pages.of(page, size, Sorts.toSort(null, "createdAt"));
        var result = playlistRepository.search(mine, search, currentUser, pageable);
        return PageResponse.of(result, playlist ->
                Mappers.toPlaylistResponse(playlist, playlistTrackRepository.countByPlaylistId(playlist.getId())));
    }

    @Override
    @Transactional
    public PlaylistResponse create(User currentUser, PlaylistRequest request) {
        Playlist playlist = new Playlist();
        playlist.setUser(currentUser);
        applyRequest(playlist, request);
        Playlist saved = playlistRepository.save(playlist);
        return Mappers.toPlaylistResponse(saved, 0);
    }

    @Override
    @Transactional(readOnly = true)
    public PlaylistDetailResponse getById(User currentUser, Long id) {
        Playlist playlist = playlistRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Плейлист не найден"));
        checkVisible(playlist, currentUser);
        var playlistTracks = playlistTrackRepository.findByPlaylistIdOrderByPositionAsc(id);
        return Mappers.toPlaylistDetail(playlist, playlistTracks);
    }

    @Override
    @Transactional
    public PlaylistResponse update(User currentUser, Long id, PlaylistRequest request) {
        Playlist playlist = playlistRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Плейлист не найден"));
        checkOwner(playlist, currentUser);
        String oldCoverUrl = playlist.getCoverUrl();
        applyRequest(playlist, request);
        Playlist saved = playlistRepository.save(playlist);
        if (oldCoverUrl != null && !oldCoverUrl.equals(saved.getCoverUrl())) {
            fileStorageService.deleteIfUploaded(oldCoverUrl);
        }
        return Mappers.toPlaylistResponse(saved, playlistTrackRepository.countByPlaylistId(id));
    }
    @Override
    @Transactional
    public void delete(User currentUser, Long id) {
        Playlist playlist = playlistRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Плейлист не найден"));
        checkOwner(playlist, currentUser);
        fileStorageService.deleteIfUploaded(playlist.getCoverUrl());
        playlistRepository.delete(playlist);
    }

    @Override
    @Transactional
    public void addTrack(User currentUser, Long playlistId, Long trackId) {
        Playlist playlist = playlistRepository.findById(playlistId)
                .orElseThrow(() -> new NotFoundException("Плейлист не найден"));
        checkOwner(playlist, currentUser);
        Track track = trackRepository.findById(trackId)
                .orElseThrow(() -> new NotFoundException("Трек не найден"));
        if (playlistTrackRepository.existsByPlaylistIdAndTrackId(playlistId, trackId)) {
            throw new ConflictException("Трек уже добавлен в плейлист");
        }
        PlaylistTrack playlistTrack = new PlaylistTrack();
        playlistTrack.setPlaylist(playlist);
        playlistTrack.setTrack(track);
        playlistTrack.setPosition((int) playlistTrackRepository.countByPlaylistId(playlistId));
        playlistTrackRepository.save(playlistTrack);
    }

    @Override
    @Transactional
    public void removeTrack(User currentUser, Long playlistId, Long trackId) {
        Playlist playlist = playlistRepository.findById(playlistId)
                .orElseThrow(() -> new NotFoundException("Плейлист не найден"));
        checkOwner(playlist, currentUser);
        long deleted = playlistTrackRepository.deleteByPlaylistIdAndTrackId(playlistId, trackId);
        if (deleted == 0) {
            throw new NotFoundException("Трек не найден в плейлисте");
        }
    }

    private void checkOwner(Playlist playlist, User currentUser) {
        if (!playlist.getUser().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("Плейлист принадлежит другому пользователю");
        }
    }

    private void checkVisible(Playlist playlist, User currentUser) {
        boolean owner = playlist.getUser().getId().equals(currentUser.getId());
        if (!owner && !Boolean.TRUE.equals(playlist.getIsPublic())) {
            throw new AccessDeniedException("Плейлист является личным");
        }
    }

    private void applyRequest(Playlist playlist, PlaylistRequest request) {
        playlist.setTitle(request.title());
        playlist.setDescription(request.description());
        if (request.isPublic() != null) {
            playlist.setIsPublic(request.isPublic());
        }
        // coverUrl == null означает «оставить обложку без изменений»
        // (не все клиенты передают это поле)
        if (request.coverUrl() != null) {
            playlist.setCoverUrl(request.coverUrl());
        }
    }
}
