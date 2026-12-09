package com.soundwave.backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.soundwave.backend.entity.Album;
import com.soundwave.backend.entity.Artist;
import com.soundwave.backend.entity.Genre;
import com.soundwave.backend.entity.Track;
import com.soundwave.backend.repository.AlbumRepository;
import com.soundwave.backend.repository.ArtistRepository;
import com.soundwave.backend.repository.TrackRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.Map;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CatalogControllerIT {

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

    private static RequestPostProcessor asAdmin(String username) {
        return user(username).roles("ADMIN");
    }

    private Artist createArtist(String name) {
        Artist artist = new Artist();
        artist.setName(name);
        artist.setCountry("Россия");
        return artistRepository.save(artist);
    }

    private Album createAlbum(Artist artist, String title) {
        Album album = new Album();
        album.setArtist(artist);
        album.setTitle(title);
        return albumRepository.save(album);
    }

    private Track createTrack(Album album, String title) {
        Track track = new Track();
        track.setAlbum(album);
        track.setTitle(title);
        track.setTrackNumber(1);
        track.setDurationSeconds(180);
        track.setAudioUrl("https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3");
        return trackRepository.save(track);
    }

    private String registerAndGetToken(String suffix) throws Exception {
        String response = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "cat_" + suffix,
                                "email", "cat_" + suffix + "@example.com",
                                "password", "secret1"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("token").asText();
    }

    @Test
    void artistsListIsPublic() throws Exception {
        mockMvc.perform(get("/api/v1/artists"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.page").value(0));
    }

    @Test
    @WithMockUser(username = "catalogTester", roles = "USER")
    void createArtistRequiresAdmin() throws Exception {
        String suffix = String.valueOf(System.nanoTime());
        String body = objectMapper.writeValueAsString(Map.of("name", "Artist-" + suffix));

        mockMvc.perform(post("/api/v1/artists")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/artists")
                        .with(asAdmin("catalogAdmin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Artist-" + suffix));
    }

    @Test
    void albumCrudAndTrackPlay() throws Exception {
        String suffix = String.valueOf(System.nanoTime());
        Artist artist = createArtist("CatalogArtist-" + suffix);
        Album album = createAlbum(artist, "CatalogAlbum-" + suffix);
        Track track = createTrack(album, "CatalogTrack-" + suffix);
        String listenerToken = registerAndGetToken("listener" + suffix);

        // Детали альбома видны всем
        mockMvc.perform(get("/api/v1/albums/" + album.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tracks[0].id").value(track.getId()));

        // Топ доступен
        mockMvc.perform(get("/api/v1/tracks/top"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        // Прослушивание без токена запрещено
        mockMvc.perform(post("/api/v1/tracks/" + track.getId() + "/play"))
                .andExpect(status().isUnauthorized());

        // Прослушивание с токеном фиксируется
        mockMvc.perform(post("/api/v1/tracks/" + track.getId() + "/play")
                        .header("Authorization", "Bearer " + listenerToken))
                .andExpect(status().isNoContent());

        Long playsAfter = trackRepository.findById(track.getId()).orElseThrow().getPlaysCount();
        Assertions.assertEquals(1L, playsAfter);

        // Удаление трека только для админа
        mockMvc.perform(delete("/api/v1/tracks/" + track.getId())
                        .with(user("tester").roles("USER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/tracks/" + track.getId())
                        .with(asAdmin("admin")))
                .andExpect(status().isNoContent());
    }

    @Test
    void tracksSearchFiltersByGenre() throws Exception {
        String suffix = String.valueOf(System.nanoTime());
        Artist artist = createArtist("GenreArtist-" + suffix);
        Album album = createAlbum(artist, "GenreAlbum-" + suffix);
        Track rock = createTrack(album, "RockTrack-" + suffix);
        rock.setGenre(Genre.ROCK);
        trackRepository.save(rock);

        mockMvc.perform(get("/api/v1/tracks").param("genre", "ROCK").param("search", "RockTrack-" + suffix))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(rock.getId()))
                .andExpect(jsonPath("$.content[0].genre").value("ROCK"));
    }
}
