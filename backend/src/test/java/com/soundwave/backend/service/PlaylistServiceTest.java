package com.soundwave.backend.service;

import com.soundwave.backend.dto.request.PlaylistRequest;
import com.soundwave.backend.dto.response.PlaylistDetailResponse;
import com.soundwave.backend.dto.response.PlaylistResponse;
import com.soundwave.backend.entity.Playlist;
import com.soundwave.backend.entity.Track;
import com.soundwave.backend.entity.User;
import com.soundwave.backend.exception.ConflictException;
import com.soundwave.backend.exception.NotFoundException;
import com.soundwave.backend.repository.PlaylistRepository;
import com.soundwave.backend.repository.PlaylistTrackRepository;
import com.soundwave.backend.repository.TrackRepository;
import com.soundwave.backend.service.impl.PlaylistServiceImpl;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlaylistServiceTest {

    @Mock
    private PlaylistRepository playlistRepository;

    @Mock
    private PlaylistTrackRepository playlistTrackRepository;

    @Mock
    private TrackRepository trackRepository;

    @Mock
    private FileStorageService fileStorageService;

    @InjectMocks
    private PlaylistServiceImpl playlistService;

    private User owner() {
        User user = new User();
        user.setId(1L);
        user.setUsername("owner");
        return user;
    }

    private User stranger() {
        User user = new User();
        user.setId(2L);
        user.setUsername("stranger");
        return user;
    }

    private Playlist playlist(boolean isPublic) {
        Playlist playlist = new Playlist();
        playlist.setId(10L);
        playlist.setUser(owner());
        playlist.setTitle("Ночной драйв");
        playlist.setIsPublic(isPublic);
        return playlist;
    }

    @Test
    void createPlaylistSetsOwner() {
        when(playlistRepository.save(any(Playlist.class))).thenAnswer(invocation -> {
            Playlist saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        PlaylistResponse response = playlistService.create(owner(),
                new PlaylistRequest("Микс", "описание", true, null));

        assertEquals("Микс", response.title());
        assertEquals(0L, response.tracksCount());
        assertEquals("owner", response.owner().username());
    }

    @Test
    void privatePlaylistInvisibleToStranger() {
        when(playlistRepository.findById(10L)).thenReturn(Optional.of(playlist(false)));

        assertThrows(AccessDeniedException.class, () -> playlistService.getById(stranger(), 10L));
    }

    @Test
    void publicPlaylistVisibleToStranger() {
        when(playlistRepository.findById(10L)).thenReturn(Optional.of(playlist(true)));
        when(playlistTrackRepository.findByPlaylistIdOrderByPositionAsc(10L)).thenReturn(java.util.List.of());

        PlaylistDetailResponse detail = playlistService.getById(stranger(), 10L);

        assertEquals(10L, detail.id());
    }

    @Test
    void missingPlaylistThrows() {
        when(playlistRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> playlistService.getById(owner(), 99L));
    }

    @Test
    void addTrackByNonOwnerDenied() {
        when(playlistRepository.findById(10L)).thenReturn(Optional.of(playlist(true)));

        assertThrows(AccessDeniedException.class,
                () -> playlistService.addTrack(stranger(), 10L, 5L));
        verify(playlistTrackRepository, never()).save(any());
    }

    @Test
    void addDuplicateTrackConflicts() {
        User owner = owner();
        when(playlistRepository.findById(10L)).thenReturn(Optional.of(playlist(true)));
        Track track = new Track();
        track.setId(5L);
        when(trackRepository.findById(5L)).thenReturn(Optional.of(track));
        when(playlistTrackRepository.existsByPlaylistIdAndTrackId(10L, 5L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> playlistService.addTrack(owner, 10L, 5L));
    }

    @Test
    void addTrackAppendsToEnd() {
        User owner = owner();
        when(playlistRepository.findById(10L)).thenReturn(Optional.of(playlist(true)));
        Track track = new Track();
        track.setId(5L);
        when(trackRepository.findById(5L)).thenReturn(Optional.of(track));
        when(playlistTrackRepository.existsByPlaylistIdAndTrackId(10L, 5L)).thenReturn(false);
        when(playlistTrackRepository.countByPlaylistId(10L)).thenReturn(3L);

        playlistService.addTrack(owner, 10L, 5L);

        verify(playlistTrackRepository).save(org.mockito.ArgumentMatchers.argThat(
                pt -> pt.getPosition() == 3));
    }

    @Test
    void removeMissingTrackThrows() {
        when(playlistRepository.findById(10L)).thenReturn(Optional.of(playlist(true)));
        when(playlistTrackRepository.deleteByPlaylistIdAndTrackId(10L, 5L)).thenReturn(0L);

        assertThrows(NotFoundException.class, () -> playlistService.removeTrack(owner(), 10L, 5L));
    }
}
