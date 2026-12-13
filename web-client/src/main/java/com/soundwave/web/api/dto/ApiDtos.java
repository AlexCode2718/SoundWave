package com.soundwave.web.api.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/** DTO-записи, зеркалящие контракты SoundWave API. */
public final class ApiDtos {

    private ApiDtos() {
    }

    // --- Запросы ---

    public record LoginRequest(String login, String password) {
    }

    public record RegisterRequest(String username, String email, String password, String displayName) {
    }

    public record UpdateProfileRequest(String displayName, String avatarUrl) {
    }

    public record RoleRequest(String role) {
    }

    public record ArtistRequest(String name, String biography, String country, String avatarUrl) {
    }

    public record AlbumRequest(String title, Long artistId, LocalDate releaseDate, String coverUrl) {
    }

    public record TrackRequest(String title, Long albumId, Integer trackNumber, String genre,
                               Integer durationSeconds, String audioUrl, String coverUrl) {
    }

    public record PlaylistRequest(String title, String description, Boolean isPublic, String coverUrl) {
    }

    public record ReviewRequest(Integer rating, String comment) {
    }

    // --- Ответы ---

    public record PageDto<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
    }

    public record AuthResponse(String token, UserDto user) {
    }

    public record UserDto(Long id, String username, String email, String displayName,
                          String avatarUrl, String role, OffsetDateTime createdAt) {
    }

    public record UserPublicDto(Long id, String username, String displayName,
                                String avatarUrl, OffsetDateTime createdAt, String role) {
    }

    public record UserSummaryDto(Long id, String username, String displayName) {
    }

    public record ArtistSummaryDto(Long id, String name) {
    }

    public record AlbumSummaryDto(Long id, String title, String coverUrl) {
    }

    public record ArtistDto(Long id, String name, String biography, String country,
                            String avatarUrl, OffsetDateTime createdAt) {
    }

    public record ArtistDetailDto(Long id, String name, String biography, String country,
                                  String avatarUrl, OffsetDateTime createdAt, List<AlbumDto> albums) {
    }

    public record AlbumDto(Long id, String title, LocalDate releaseDate, String coverUrl,
                           ArtistSummaryDto artist) {
    }

    public record AlbumDetailDto(Long id, String title, LocalDate releaseDate, String coverUrl,
                                 ArtistSummaryDto artist, List<TrackDto> tracks) {
    }

    public record TrackDto(Long id, String title, Integer trackNumber, String genre,
                           Integer durationSeconds, String audioUrl, String coverUrl, Long playsCount,
                           AlbumSummaryDto album, ArtistSummaryDto artist,
                           Double averageRating, Long reviewsCount) {
    }

    public record PlaylistDto(Long id, String title, String description, Boolean isPublic,
                              String coverUrl, UserSummaryDto owner, Long tracksCount,
                              OffsetDateTime createdAt) {
    }

    public record PlaylistDetailDto(Long id, String title, String description, Boolean isPublic,
                                    String coverUrl, UserSummaryDto owner, OffsetDateTime createdAt,
                                    List<PlaylistTrackDto> tracks) {
    }

    public record PlaylistTrackDto(Long trackId, String title, Integer durationSeconds, String audioUrl,
                                   String coverUrl, String genre, Integer position,
                                   AlbumSummaryDto album, ArtistSummaryDto artist) {
    }

    public record ReviewDto(Long id, Integer rating, String comment, UserSummaryDto author,
                            OffsetDateTime createdAt) {
    }

    public record HistoryItemDto(Long id, OffsetDateTime listenedAt, Long trackId, String title,
                                 AlbumSummaryDto album, ArtistSummaryDto artist) {
    }

    public record FileUploadDto(String url, String kind) {
    }
}
