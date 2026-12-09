package com.soundwave.backend.service;

import com.soundwave.backend.dto.response.TrackResponse;
import com.soundwave.backend.entity.Album;
import com.soundwave.backend.entity.Artist;
import com.soundwave.backend.entity.Genre;
import com.soundwave.backend.entity.ListeningHistory;
import com.soundwave.backend.entity.Track;
import com.soundwave.backend.entity.User;
import com.soundwave.backend.exception.NotFoundException;
import com.soundwave.backend.repository.AlbumRepository;
import com.soundwave.backend.repository.ListeningHistoryRepository;
import com.soundwave.backend.repository.ReviewRepository;
import com.soundwave.backend.repository.TrackRepository;
import com.soundwave.backend.repository.UserRepository;
import com.soundwave.backend.service.impl.TrackServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrackServiceTest {

    @Mock
    private TrackRepository trackRepository;

    @Mock
    private AlbumRepository albumRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ListeningHistoryRepository listeningHistoryRepository;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private FileStorageService fileStorageService;

    @InjectMocks
    private TrackServiceImpl trackService;

    private Track sampleTrack() {
        Artist artist = new Artist();
        artist.setId(1L);
        artist.setName("Vector");
        Album album = new Album();
        album.setId(1L);
        album.setTitle("Digital Dreams");
        album.setArtist(artist);
        Track track = new Track();
        track.setId(5L);
        track.setTitle("Cyber Heart");
        track.setAlbum(album);
        track.setTrackNumber(3);
        track.setGenre(Genre.EDM);
        track.setDurationSeconds(200);
        track.setAudioUrl("https://example.com/5.mp3");
        track.setPlaysCount(10L);
        return track;
    }

    @Test
    void playSavesHistoryAndIncrementsCounter() {
        Track track = sampleTrack();
        User user = new User();
        user.setId(2L);
        user.setUsername("user");
        when(trackRepository.findById(5L)).thenReturn(Optional.of(track));
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));

        trackService.play(2L, 5L);

        ArgumentCaptor<ListeningHistory> captor = ArgumentCaptor.forClass(ListeningHistory.class);
        verify(listeningHistoryRepository).save(captor.capture());
        assertEquals(2L, captor.getValue().getUser().getId());
        assertEquals(5L, captor.getValue().getTrack().getId());
        assertNotNull(captor.getValue().getListenedAt());
        verify(trackRepository).incrementPlaysCount(5L);
    }

    @Test
    void playWithMissingTrackThrows() {
        when(trackRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> trackService.play(2L, 99L));
        verify(listeningHistoryRepository, never()).save(any());
    }

    @Test
    void getByIdReturnsTrackWithNestedAlbumAndArtist() {
        Track track = sampleTrack();
        when(trackRepository.findById(5L)).thenReturn(Optional.of(track));
        when(reviewRepository.findRatingStats(List.of(5L))).thenReturn(List.of());

        TrackResponse response = trackService.getById(5L);

        assertEquals(5L, response.id());
        assertEquals("Cyber Heart", response.title());
        assertEquals("Digital Dreams", response.album().title());
        assertEquals("Vector", response.artist().name());
        assertEquals(0L, response.reviewsCount());
    }

    @Test
    void topReturnsTracksSortedByPlays() {
        Track first = sampleTrack();
        Track second = sampleTrack();
        second.setId(6L);
        second.setPlaysCount(5L);
        when(trackRepository.findAll(org.mockito.ArgumentMatchers.<org.springframework.data.domain.Pageable>any()))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(first, second)));
        when(reviewRepository.findRatingStats(any())).thenReturn(List.of());

        List<TrackResponse> top = trackService.top();

        assertEquals(2, top.size());
        assertEquals(5L, top.get(0).id());
        assertEquals(6L, top.get(1).id());
    }
}
