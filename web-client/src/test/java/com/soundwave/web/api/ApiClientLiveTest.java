package com.soundwave.web.api;

import com.soundwave.web.api.dto.ApiDtos.AlbumDto;
import com.soundwave.web.api.dto.ApiDtos.AlbumDetailDto;
import com.soundwave.web.api.dto.ApiDtos.ArtistDetailDto;
import com.soundwave.web.api.dto.ApiDtos.AuthResponse;
import com.soundwave.web.api.dto.ApiDtos.PageDto;
import com.soundwave.web.api.dto.ApiDtos.PlaylistDetailDto;
import com.soundwave.web.api.dto.ApiDtos.PlaylistDto;
import com.soundwave.web.api.dto.ApiDtos.PlaylistRequest;
import com.soundwave.web.api.dto.ApiDtos.TrackDto;
import com.soundwave.web.api.dto.ApiDtos.UserDto;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Живой тест ApiClient против запущенного backend.
 * Если backend недоступен — тест пропускается (assumeTrue).
 * Адрес backend берётся из переменной окружения SOUNDWAVE_API_URL
 * (по умолчанию http://localhost:8080).
 */
class ApiClientLiveTest {

    private static String baseUrl;
    private static SessionTokenProvider tokenProvider;
    private static ApiClient api;
    private static String token;

    @BeforeAll
    static void setUp() {
        baseUrl = System.getenv().getOrDefault("SOUNDWAVE_API_URL", "http://localhost:8080");
        boolean available = false;
        try {
            var uri = java.net.URI.create(baseUrl);
            int port = uri.getPort() == -1 ? ("https".equals(uri.getScheme()) ? 443 : 80) : uri.getPort();
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(uri.getHost(), port), 1500);
                available = true;
            }
        } catch (Exception ignored) {
            // backend недоступен
        }
        Assumptions.assumeTrue(available, "Backend недоступен по адресу " + baseUrl + " — тест пропущен");
        tokenProvider = Mockito.mock(SessionTokenProvider.class);
        api = new ApiClient(baseUrl, tokenProvider);
    }

    private void useToken(String newToken) {
        token = newToken;
        Mockito.when(tokenProvider.getCurrentToken()).thenReturn(token);
    }

    @Test
    void loginReturnsTokenAndUser() {
        AuthResponse auth = api.login(new com.soundwave.web.api.dto.ApiDtos.LoginRequest("user", "user"));
        assertNotNull(auth.token());
        assertNotNull(auth.user());
        assertEquals("user", auth.user().username());
        assertEquals("USER", auth.user().role());
        useToken(auth.token());
    }

    @Test
    void topTracksDeserializeCorrectly() {
        loginFirst();
        List<TrackDto> top = api.topTracks();
        assertFalse(top.isEmpty());
        TrackDto first = top.get(0);
        assertNotNull(first.title());
        assertNotNull(first.album());
        assertNotNull(first.artist());
        assertNotNull(first.audioUrl());
        assertNotNull(first.playsCount());
    }

    @Test
    void tracksSearchWithCyrillic() {
        loginFirst();
        PageDto<TrackDto> page = api.listTracks("снег", null, null, null, 0, 5, "title,asc");
        assertTrue(page.totalElements() >= 1);
        assertEquals("Первый снег", page.content().get(0).title());
    }

    @Test
    void albumAndArtistDeserialize() {
        loginFirst();
        PageDto<AlbumDto> albums = api.listAlbums(null, null, 0, 5, null);
        assertFalse(albums.content().isEmpty());
        AlbumDetailDto album = api.getAlbum(albums.content().get(0).id());
        assertNotNull(album.title());
        assertNotNull(album.artist());
        assertFalse(album.tracks().isEmpty());

        ArtistDetailDto artist = api.getArtist(album.artist().id());
        assertNotNull(artist.name());
        assertFalse(artist.albums().isEmpty());
    }

    @Test
    void playlistLifecycle() {
        loginFirst();
        PlaylistDto created = api.createPlaylist(new PlaylistRequest(
                "Живой тест-плейлист", "создан интеграционным тестом", true, null));
        assertNotNull(created.id());
        try {
            api.addPlaylistTrack(created.id(), 1L);
            PlaylistDetailDto detail = api.getPlaylist(created.id());
            assertEquals(1, detail.tracks().size());
            assertNotNull(detail.tracks().get(0).title());

            api.removePlaylistTrack(created.id(), 1L);
            detail = api.getPlaylist(created.id());
            assertTrue(detail.tracks().isEmpty());
        } finally {
            api.deletePlaylist(created.id());
        }
    }

    @Test
    void historyRequiresAuthAndReturnsPage() {
        loginFirst();
        var history = api.getHistory(0, 5);
        assertTrue(history.totalElements() >= 1);
    }

    @Test
    void invalidCredentialsThrowApiError() {
        ApiCallException exc = org.junit.jupiter.api.Assertions.assertThrows(ApiCallException.class,
                () -> api.login(new com.soundwave.web.api.dto.ApiDtos.LoginRequest("user", "wrong-password")));
        assertEquals(401, exc.getStatus());
        assertTrue(exc.isUnauthorized());
    }

    private void loginFirst() {
        if (token == null) {
            AuthResponse auth = api.login(
                    new com.soundwave.web.api.dto.ApiDtos.LoginRequest("user", "user"));
            useToken(auth.token());
        }
    }
}
