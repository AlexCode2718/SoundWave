package com.soundwave.web.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.soundwave.web.api.dto.ApiDtos.AlbumDetailDto;
import com.soundwave.web.api.dto.ApiDtos.AlbumDto;
import com.soundwave.web.api.dto.ApiDtos.AlbumRequest;
import com.soundwave.web.api.dto.ApiDtos.ArtistDetailDto;
import com.soundwave.web.api.dto.ApiDtos.ArtistDto;
import com.soundwave.web.api.dto.ApiDtos.ArtistRequest;
import com.soundwave.web.api.dto.ApiDtos.AuthResponse;
import com.soundwave.web.api.dto.ApiDtos.FileUploadDto;
import com.soundwave.web.api.dto.ApiDtos.HistoryItemDto;
import com.soundwave.web.api.dto.ApiDtos.LoginRequest;
import com.soundwave.web.api.dto.ApiDtos.PageDto;
import com.soundwave.web.api.dto.ApiDtos.PlaylistDetailDto;
import com.soundwave.web.api.dto.ApiDtos.PlaylistDto;
import com.soundwave.web.api.dto.ApiDtos.PlaylistRequest;
import com.soundwave.web.api.dto.ApiDtos.RegisterRequest;
import com.soundwave.web.api.dto.ApiDtos.ReviewDto;
import com.soundwave.web.api.dto.ApiDtos.ReviewRequest;
import com.soundwave.web.api.dto.ApiDtos.RoleRequest;
import com.soundwave.web.api.dto.ApiDtos.TrackDto;
import com.soundwave.web.api.dto.ApiDtos.TrackRequest;
import com.soundwave.web.api.dto.ApiDtos.UpdateProfileRequest;
import com.soundwave.web.api.dto.ApiDtos.UserDto;
import com.soundwave.web.api.dto.ApiDtos.UserPublicDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.web.util.UriBuilder;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Supplier;

/** HTTP-клиент SoundWave API на Spring RestClient. */
@Component
public class ApiClient {

    private static final ObjectMapper ERROR_MAPPER = new ObjectMapper();
    private static final ParameterizedTypeReference<List<TrackDto>> TRACK_LIST =
            new ParameterizedTypeReference<>() {
            };

    private final RestClient restClient;
    private final String baseUrl;

    public ApiClient(@Value("${soundwave.api.url}") String baseUrl, SessionTokenProvider tokenProvider) {
        this.baseUrl = baseUrl;
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestInterceptor((request, body, execution) -> {
                    String token = tokenProvider.getCurrentToken();
                    if (token != null) {
                        request.getHeaders().set("Authorization", "Bearer " + token);
                    }
                    return execution.execute(request, body);
                })
                .build();
    }

    /**
     * Приводит URL медиафайла к абсолютному: загруженные сервером файлы
     * отдаются по относительным путям (/api/v1/files/...), которые в браузере
     * должны разрешаться относительно адреса backend API.
     */
    public String resolveMediaUrl(String url) {
        if (url == null || url.isBlank()) {
            return url;
        }
        if (url.startsWith("http://") || url.startsWith("https://") || url.startsWith("data:")) {
            return url;
        }
        String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        return url.startsWith("/") ? base + url : base + "/" + url;
    }

    /**
     * Разрешает URL аудиофайла трека для воспроизведения в браузере.
     *
     * Внешние ссылки пропускаются через прокси backend'а
     * ({@code /api/v1/files/proxy}): элемент {@code <audio>} стримит чужие
     * файлы через собственный сетевой стек, и на некоторых сетях это зависит
     * от конкретного соединения — часть треков «запускается», часть зависает
     * на загрузке (desktop-плеер, использующий другой HTTP-стек, при этом
     * играет все). Файлы, загруженные на сервер, отдаются как раньше.
     */
    public String resolveAudioUrl(String url) {
        if (url == null || url.isBlank()) {
            return url;
        }
        // Проксируем только изначально внешние ссылки: файлы, загруженные на
        // backend, отдаются напрямую (их адрес и так локальный)
        if (url.startsWith("http://") || url.startsWith("https://")) {
            String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
            return base + "/api/v1/files/proxy?url=" + URLEncoder.encode(url, StandardCharsets.UTF_8);
        }
        return resolveMediaUrl(url);
    }

    /** Загружает файл (аудио или изображение) на backend; возвращает публичный URL. */
    public FileUploadDto uploadFile(byte[] content, String filename, String contentType) {
        return call(() -> {
            MultipartBodyBuilder bodyBuilder = new MultipartBodyBuilder();
            bodyBuilder.part("file", new ByteArrayResource(content))
                    .filename(filename)
                    .contentType(MediaType.parseMediaType(contentType));
            ResponseEntity<FileUploadDto> response = restClient.post()
                    .uri("/api/v1/files/upload")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(bodyBuilder.build())
                    .retrieve()
                    .toEntity(FileUploadDto.class);
            return response.getBody();
        });
    }

    // --- Аутентификация и пользователи ---

    public AuthResponse login(LoginRequest request) {
        return call(() -> restClient.post().uri("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON).body(request)
                .retrieve().body(AuthResponse.class));
    }

    public AuthResponse register(RegisterRequest request) {
        return call(() -> restClient.post().uri("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON).body(request)
                .retrieve().body(AuthResponse.class));
    }

    public UserDto me() {
        return call(() -> restClient.get().uri("/api/v1/auth/me")
                .retrieve().body(UserDto.class));
    }

    public UserDto updateProfile(UpdateProfileRequest request) {
        return call(() -> restClient.put().uri("/api/v1/users/me")
                .contentType(MediaType.APPLICATION_JSON).body(request)
                .retrieve().body(UserDto.class));
    }

    public UserPublicDto getUser(Long id) {
        return call(() -> restClient.get().uri("/api/v1/users/{id}", id)
                .retrieve().body(UserPublicDto.class));
    }

    public PageDto<UserDto> listUsers(int page, int size) {
        return call(() -> restClient.get()
                .uri(builder -> builder.path("/api/v1/users")
                        .queryParam("page", page).queryParam("size", size).build())
                .retrieve().body(new ParameterizedTypeReference<PageDto<UserDto>>() {
                }));
    }

    public UserDto changeRole(Long id, String role) {
        return call(() -> restClient.patch().uri("/api/v1/users/{id}/role", id)
                .contentType(MediaType.APPLICATION_JSON).body(new RoleRequest(role))
                .retrieve().body(UserDto.class));
    }

    public PageDto<HistoryItemDto> getHistory(int page, int size) {
        return call(() -> restClient.get()
                .uri(builder -> builder.path("/api/v1/users/me/history")
                        .queryParam("page", page).queryParam("size", size).build())
                .retrieve().body(new ParameterizedTypeReference<PageDto<HistoryItemDto>>() {
                }));
    }

    // --- Исполнители ---

    public PageDto<ArtistDto> listArtists(String search, int page, int size, String sort) {
        return call(() -> restClient.get()
                .uri(builder -> {
                    builder.path("/api/v1/artists").queryParam("page", page).queryParam("size", size);
                    addIfPresent(builder, "search", search);
                    addIfPresent(builder, "sort", sort);
                    return builder.build();
                })
                .retrieve().body(new ParameterizedTypeReference<PageDto<ArtistDto>>() {
                }));
    }

    public ArtistDetailDto getArtist(Long id) {
        return call(() -> restClient.get().uri("/api/v1/artists/{id}", id)
                .retrieve().body(ArtistDetailDto.class));
    }

    public ArtistDto createArtist(ArtistRequest request) {
        return call(() -> restClient.post().uri("/api/v1/artists")
                .contentType(MediaType.APPLICATION_JSON).body(request)
                .retrieve().body(ArtistDto.class));
    }

    public ArtistDto updateArtist(Long id, ArtistRequest request) {
        return call(() -> restClient.put().uri("/api/v1/artists/{id}", id)
                .contentType(MediaType.APPLICATION_JSON).body(request)
                .retrieve().body(ArtistDto.class));
    }

    public void deleteArtist(Long id) {
        call(() -> restClient.delete().uri("/api/v1/artists/{id}", id)
                .retrieve().toBodilessEntity());
    }

    // --- Альбомы ---

    public PageDto<AlbumDto> listAlbums(String search, Long artistId, int page, int size, String sort) {
        return call(() -> restClient.get()
                .uri(builder -> {
                    builder.path("/api/v1/albums").queryParam("page", page).queryParam("size", size);
                    addIfPresent(builder, "search", search);
                    if (artistId != null) {
                        builder.queryParam("artistId", artistId);
                    }
                    addIfPresent(builder, "sort", sort);
                    return builder.build();
                })
                .retrieve().body(new ParameterizedTypeReference<PageDto<AlbumDto>>() {
                }));
    }

    public AlbumDetailDto getAlbum(Long id) {
        return call(() -> restClient.get().uri("/api/v1/albums/{id}", id)
                .retrieve().body(AlbumDetailDto.class));
    }

    public AlbumDto createAlbum(AlbumRequest request) {
        return call(() -> restClient.post().uri("/api/v1/albums")
                .contentType(MediaType.APPLICATION_JSON).body(request)
                .retrieve().body(AlbumDto.class));
    }

    public AlbumDto updateAlbum(Long id, AlbumRequest request) {
        return call(() -> restClient.put().uri("/api/v1/albums/{id}", id)
                .contentType(MediaType.APPLICATION_JSON).body(request)
                .retrieve().body(AlbumDto.class));
    }

    public void deleteAlbum(Long id) {
        call(() -> restClient.delete().uri("/api/v1/albums/{id}", id)
                .retrieve().toBodilessEntity());
    }

    // --- Треки ---

    public PageDto<TrackDto> listTracks(String search, String genre, Long albumId, Long artistId,
                                        int page, int size, String sort) {
        return call(() -> restClient.get()
                .uri(builder -> {
                    builder.path("/api/v1/tracks").queryParam("page", page).queryParam("size", size);
                    addIfPresent(builder, "search", search);
                    addIfPresent(builder, "genre", genre);
                    if (albumId != null) {
                        builder.queryParam("albumId", albumId);
                    }
                    if (artistId != null) {
                        builder.queryParam("artistId", artistId);
                    }
                    addIfPresent(builder, "sort", sort);
                    return builder.build();
                })
                .retrieve().body(new ParameterizedTypeReference<PageDto<TrackDto>>() {
                }));
    }

    public TrackDto getTrack(Long id) {
        return call(() -> restClient.get().uri("/api/v1/tracks/{id}", id)
                .retrieve().body(TrackDto.class));
    }

    public List<TrackDto> topTracks() {
        return call(() -> restClient.get().uri("/api/v1/tracks/top")
                .retrieve().body(TRACK_LIST));
    }

    public void play(Long trackId) {
        call(() -> restClient.post().uri("/api/v1/tracks/{id}/play", trackId)
                .retrieve().toBodilessEntity());
    }

    public TrackDto createTrack(TrackRequest request) {
        return call(() -> restClient.post().uri("/api/v1/tracks")
                .contentType(MediaType.APPLICATION_JSON).body(request)
                .retrieve().body(TrackDto.class));
    }

    public TrackDto updateTrack(Long id, TrackRequest request) {
        return call(() -> restClient.put().uri("/api/v1/tracks/{id}", id)
                .contentType(MediaType.APPLICATION_JSON).body(request)
                .retrieve().body(TrackDto.class));
    }

    public void deleteTrack(Long id) {
        call(() -> restClient.delete().uri("/api/v1/tracks/{id}", id)
                .retrieve().toBodilessEntity());
    }

    // --- Плейлисты ---

    public PageDto<PlaylistDto> listPlaylists(Boolean mine, String search, int page, int size) {
        return call(() -> restClient.get()
                .uri(builder -> {
                    builder.path("/api/v1/playlists").queryParam("page", page).queryParam("size", size);
                    if (mine != null) {
                        builder.queryParam("mine", mine);
                    }
                    addIfPresent(builder, "search", search);
                    return builder.build();
                })
                .retrieve().body(new ParameterizedTypeReference<PageDto<PlaylistDto>>() {
                }));
    }

    public PlaylistDto createPlaylist(PlaylistRequest request) {
        return call(() -> restClient.post().uri("/api/v1/playlists")
                .contentType(MediaType.APPLICATION_JSON).body(request)
                .retrieve().body(PlaylistDto.class));
    }

    public PlaylistDetailDto getPlaylist(Long id) {
        return call(() -> restClient.get().uri("/api/v1/playlists/{id}", id)
                .retrieve().body(PlaylistDetailDto.class));
    }

    public PlaylistDto updatePlaylist(Long id, PlaylistRequest request) {
        return call(() -> restClient.put().uri("/api/v1/playlists/{id}", id)
                .contentType(MediaType.APPLICATION_JSON).body(request)
                .retrieve().body(PlaylistDto.class));
    }

    public void deletePlaylist(Long id) {
        call(() -> restClient.delete().uri("/api/v1/playlists/{id}", id)
                .retrieve().toBodilessEntity());
    }

    public void addPlaylistTrack(Long playlistId, Long trackId) {
        call(() -> restClient.post().uri("/api/v1/playlists/{id}/tracks/{trackId}", playlistId, trackId)
                .retrieve().toBodilessEntity());
    }

    public void removePlaylistTrack(Long playlistId, Long trackId) {
        call(() -> restClient.delete().uri("/api/v1/playlists/{id}/tracks/{trackId}", playlistId, trackId)
                .retrieve().toBodilessEntity());
    }

    // --- Отзывы ---

    public PageDto<ReviewDto> listTrackReviews(Long trackId, int page, int size) {
        return call(() -> restClient.get()
                .uri(builder -> builder.path("/api/v1/tracks/{id}/reviews")
                        .queryParam("page", page).queryParam("size", size).build(trackId))
                .retrieve().body(new ParameterizedTypeReference<PageDto<ReviewDto>>() {
                }));
    }

    public ReviewDto createReview(Long trackId, ReviewRequest request) {
        return call(() -> restClient.post().uri("/api/v1/tracks/{id}/reviews", trackId)
                .contentType(MediaType.APPLICATION_JSON).body(request)
                .retrieve().body(ReviewDto.class));
    }

    public ReviewDto updateReview(Long reviewId, ReviewRequest request) {
        return call(() -> restClient.put().uri("/api/v1/reviews/{id}", reviewId)
                .contentType(MediaType.APPLICATION_JSON).body(request)
                .retrieve().body(ReviewDto.class));
    }

    public void deleteReview(Long reviewId) {
        call(() -> restClient.delete().uri("/api/v1/reviews/{id}", reviewId)
                .retrieve().toBodilessEntity());
    }

    // --- Вспомогательное ---

    private static void addIfPresent(UriBuilder builder, String name, String value) {
        if (value != null && !value.isBlank()) {
            builder.queryParam(name, value);
        }
    }

    private <T> T call(Supplier<T> supplier) {
        try {
            return supplier.get();
        } catch (RestClientResponseException e) {
            throw new ApiCallException(extractMessage(e), e.getStatusCode().value());
        } catch (ResourceAccessException e) {
            throw new ApiCallException("Backend недоступен: " + e.getMessage(), -1);
        }
    }

    private static String extractMessage(RestClientResponseException e) {
        try {
            JsonNode node = ERROR_MAPPER.readTree(e.getResponseBodyAsString());
            String message = node.path("message").asText(null);
            if (message == null || message.isBlank()) {
                return "Ошибка запроса (HTTP " + e.getStatusCode().value() + ")";
            }
            JsonNode fieldErrors = node.path("fieldErrors");
            if (fieldErrors.isObject() && !fieldErrors.isEmpty()) {
                StringBuilder sb = new StringBuilder(message);
                fieldErrors.fields().forEachRemaining(
                        entry -> sb.append("; ").append(entry.getKey()).append(": ").append(entry.getValue().asText()));
                return sb.toString();
            }
            return message;
        } catch (Exception ex) {
            return "Ошибка запроса (HTTP " + e.getStatusCode().value() + ")";
        }
    }
}
