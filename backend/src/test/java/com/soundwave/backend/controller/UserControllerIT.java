package com.soundwave.backend.controller;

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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserControllerIT {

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
                                "username", "uc_" + suffix,
                                "email", "uc_" + suffix + "@example.com",
                                "password", "secret1",
                                "displayName", "Юзер " + suffix))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("token").asText();
    }

    private long registerAndGetId(String suffix) throws Exception {
        String response = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "uc_id_" + suffix,
                                "email", "uc_id_" + suffix + "@example.com",
                                "password", "secret1"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("user").get("id").asLong();
    }

    @Test
    void usersListRequiresAdmin() throws Exception {
        String token = registerAndGetToken(String.valueOf(System.nanoTime()));

        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/users")
                        .with(org.springframework.security.test.web.servlet.request
                                .SecurityMockMvcRequestPostProcessors.user("ucAdmin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void updateOwnProfile() throws Exception {
        String token = registerAndGetToken("upd" + System.nanoTime());

        mockMvc.perform(put("/api/v1/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "displayName", "Новое имя",
                                "avatarUrl", "https://picsum.photos/seed/avatar/100/100"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Новое имя"))
                .andExpect(jsonPath("$.avatarUrl").isNotEmpty());
    }

    @Test
    void publicProfileHidesEmailAndRoleForStranger() throws Exception {
        String suffix = String.valueOf(System.nanoTime());
        long targetId = registerAndGetId("target" + suffix);
        String strangerToken = registerAndGetToken("stranger" + suffix);

        mockMvc.perform(get("/api/v1/users/" + targetId)
                        .header("Authorization", "Bearer " + strangerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.role").doesNotExist());
    }

    @Test
    void ownProfileShowsRole() throws Exception {
        String token = registerAndGetToken("self" + System.nanoTime());

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.email").isNotEmpty());
    }

    @Test
    void changeRoleByAdmin() throws Exception {
        String suffix = String.valueOf(System.nanoTime());
        long targetId = registerAndGetId("role" + suffix);

        mockMvc.perform(patch("/api/v1/users/" + targetId + "/role")
                        .with(org.springframework.security.test.web.servlet.request
                                .SecurityMockMvcRequestPostProcessors.user("ucAdmin2").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("role", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void historyEndpointReturnsPaginatedList() throws Exception {
        String suffix = String.valueOf(System.nanoTime());
        String token = registerAndGetToken("hist" + suffix);

        // Создаём трек и «слушаем» его
        Artist artist = new Artist();
        artist.setName("HistArtist-" + suffix);
        artist = artistRepository.save(artist);
        Album album = new Album();
        album.setArtist(artist);
        album.setTitle("HistAlbum-" + suffix);
        album = albumRepository.save(album);
        Track track = new Track();
        track.setAlbum(album);
        track.setTitle("HistTrack-" + suffix);
        track.setTrackNumber(1);
        track.setDurationSeconds(100);
        track.setAudioUrl("https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3");
        track = trackRepository.save(track);

        mockMvc.perform(post("/api/v1/tracks/" + track.getId() + "/play")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/users/me/history")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].trackId").value(track.getId()))
                .andExpect(jsonPath("$.page").value(0));
    }
}
