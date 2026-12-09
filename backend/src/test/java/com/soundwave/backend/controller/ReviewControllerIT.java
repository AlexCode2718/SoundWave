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
import org.springframework.security.test.context.support.WithMockUser;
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
class ReviewControllerIT {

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

    @Autowired
    private com.soundwave.backend.repository.UserRepository userRepository;

    private String registerAndGetToken(String suffix) throws Exception {
        String response = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "rev_" + suffix,
                                "email", "rev_" + suffix + "@example.com",
                                "password", "secret1"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("token").asText();
    }

    /** Регистрирует пользователя, повышает его до ADMIN в БД и логинится заново (роль живёт в JWT-claims). */
    private String registerAdminAndGetToken(String suffix) throws Exception {
        String username = "rev_adm_" + suffix;
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", username,
                                "email", username + "@example.com",
                                "password", "secret1"))))
                .andExpect(status().isCreated());
        userRepository.findByUsername(username).ifPresent(user -> {
            user.setRole(com.soundwave.backend.entity.Role.ADMIN);
            userRepository.save(user);
        });
        String response = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "login", username, "password", "secret1"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("token").asText();
    }

    private long createTrackWithAlbum(String suffix) {
        Artist artist = new Artist();
        artist.setName("RevArtist-" + suffix);
        artist = artistRepository.save(artist);
        Album album = new Album();
        album.setArtist(artist);
        album.setTitle("RevAlbum-" + suffix);
        album = albumRepository.save(album);
        Track track = new Track();
        track.setAlbum(album);
        track.setTitle("RevTrack-" + suffix);
        track.setTrackNumber(1);
        track.setDurationSeconds(200);
        track.setAudioUrl("https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3");
        return trackRepository.save(track).getId();
    }

    @Test
    void reviewLifecycle() throws Exception {
        String suffix = String.valueOf(System.nanoTime());
        long trackId = createTrackWithAlbum(suffix);
        String tokenA = registerAndGetToken("a" + suffix);
        String tokenB = registerAndGetToken("b" + suffix);
        String adminToken = registerAdminAndGetToken(suffix);

        // Создание отзыва
        String created = mockMvc.perform(post("/api/v1/tracks/" + trackId + "/reviews")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "rating", 5, "comment", "Отличный трек!"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(5))
                .andReturn().getResponse().getContentAsString();
        long reviewId = objectMapper.readTree(created).get("id").asLong();

        // Дубликат — конфликт
        mockMvc.perform(post("/api/v1/tracks/" + trackId + "/reviews")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("rating", 3))))
                .andExpect(status().isConflict());

        // Чужой не может редактировать
        mockMvc.perform(put("/api/v1/reviews/" + reviewId)
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("rating", 1))))
                .andExpect(status().isForbidden());

        // Владелец может редактировать
        mockMvc.perform(put("/api/v1/reviews/" + reviewId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("rating", 4, "comment", "Подумаю ещё раз"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating").value(4));

        // Список отзывов виден публично
        mockMvc.perform(get("/api/v1/tracks/" + trackId + "/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(reviewId));

        // Средний рейтинг отображается в треке
        mockMvc.perform(get("/api/v1/tracks/" + trackId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewsCount").value(1))
                .andExpect(jsonPath("$.averageRating").value(4.0));

        // Чужой не может удалить, админ может
        mockMvc.perform(delete("/api/v1/reviews/" + reviewId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/reviews/" + reviewId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void createReviewRequiresAuth() throws Exception {
        String suffix = String.valueOf(System.nanoTime());
        long trackId = createTrackWithAlbum(suffix);

        mockMvc.perform(post("/api/v1/tracks/" + trackId + "/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("rating", 5))))
                .andExpect(status().isUnauthorized());
    }
}
