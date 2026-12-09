package com.soundwave.backend.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.soundwave.backend.entity.Album;
import com.soundwave.backend.entity.Artist;
import com.soundwave.backend.entity.Track;
import com.soundwave.backend.repository.AlbumRepository;
import com.soundwave.backend.repository.ArtistRepository;
import com.soundwave.backend.repository.TrackRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PlaylistControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ArtistRepository artistRepository;

    @Autowired
    private AlbumRepository albumRepository;

    @Autowired
    private TrackRepository trackRepository;

    private String registerAndGetToken(String suffix) throws Exception {
        String response = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "pl_" + suffix,
                                "email", "pl_" + suffix + "@example.com",
                                "password", "secret1"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        try {
            return objectMapper.readTree(response).get("token").asText();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private Track createTrack(String suffix) {
        Artist artist = new Artist();
        artist.setName("PLArtist-" + suffix);
        artist = artistRepository.save(artist);
        Album album = new Album();
        album.setArtist(artist);
        album.setTitle("PLAlbum-" + suffix);
        album = albumRepository.save(album);
        Track track = new Track();
        track.setAlbum(album);
        track.setTitle("PLTrack-" + suffix);
        track.setTrackNumber(1);
        track.setDurationSeconds(120);
        track.setAudioUrl("https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3");
        return trackRepository.save(track);
    }

    @Test
    void fullPlaylistLifecycle() throws Exception {
        String suffix = String.valueOf(System.nanoTime());
        String ownerToken = registerAndGetToken("own" + suffix);
        String strangerToken = registerAndGetToken("str" + suffix);
        Track track = createTrack(suffix);

        // Создание плейлиста (личный по умолчанию)
        String created = mockMvc.perform(post("/api/v1/playlists")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Ночной драйв",
                                "description", "Для поездок",
                                "isPublic", false))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isPublic").value(false))
                .andReturn().getResponse().getContentAsString();
        long playlistId = objectMapper.readTree(created).get("id").asLong();

        // Чужой личный плейлист невидим
        mockMvc.perform(get("/api/v1/playlists/" + playlistId)
                        .header("Authorization", "Bearer " + strangerToken))
                .andExpect(status().isForbidden());

        // Добавление трека владельцем
        mockMvc.perform(post("/api/v1/playlists/" + playlistId + "/tracks/" + track.getId())
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNoContent());

        // Дубликат — конфликт
        mockMvc.perform(post("/api/v1/playlists/" + playlistId + "/tracks/" + track.getId())
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isConflict());

        // Чужой не может добавить трек в чужой плейлист
        mockMvc.perform(post("/api/v1/playlists/" + playlistId + "/tracks/" + track.getId())
                        .header("Authorization", "Bearer " + strangerToken))
                .andExpect(status().isForbidden());

        // Делаем публичным — теперь виден чужому
        mockMvc.perform(put("/api/v1/playlists/" + playlistId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Ночной драйв",
                                "isPublic", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isPublic").value(true));

        mockMvc.perform(get("/api/v1/playlists/" + playlistId)
                        .header("Authorization", "Bearer " + strangerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tracks[0].trackId").value(track.getId()));

        // Чужой не может редактировать
        mockMvc.perform(put("/api/v1/playlists/" + playlistId)
                        .header("Authorization", "Bearer " + strangerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "Взлом", "isPublic", true))))
                .andExpect(status().isForbidden());

        // Удаление трека из плейлиста
        mockMvc.perform(delete("/api/v1/playlists/" + playlistId + "/tracks/" + track.getId())
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNoContent());

        // Удаление плейлиста владельцем
        mockMvc.perform(delete("/api/v1/playlists/" + playlistId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/playlists/" + playlistId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void playlistsListRequiresAuth() throws Exception {
        mockMvc.perform(get("/api/v1/playlists"))
                .andExpect(status().isUnauthorized());
    }
}
