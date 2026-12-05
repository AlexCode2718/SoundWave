package com.soundwave.backend.mapper;

import com.soundwave.backend.dto.response.AlbumDetailResponse;
import com.soundwave.backend.dto.response.AlbumResponse;
import com.soundwave.backend.dto.response.AlbumSummary;
import com.soundwave.backend.dto.response.ArtistDetailResponse;
import com.soundwave.backend.dto.response.ArtistResponse;
import com.soundwave.backend.dto.response.ArtistSummary;
import com.soundwave.backend.dto.response.HistoryItemResponse;
import com.soundwave.backend.dto.response.PlaylistDetailResponse;
import com.soundwave.backend.dto.response.PlaylistResponse;
import com.soundwave.backend.dto.response.PlaylistTrackResponse;
import com.soundwave.backend.dto.response.ReviewResponse;
import com.soundwave.backend.dto.response.TrackResponse;
import com.soundwave.backend.dto.response.UserPublicResponse;
import com.soundwave.backend.dto.response.UserResponse;
import com.soundwave.backend.dto.response.UserSummary;
import com.soundwave.backend.entity.Album;
import com.soundwave.backend.entity.Artist;
import com.soundwave.backend.entity.ListeningHistory;
import com.soundwave.backend.entity.Playlist;
import com.soundwave.backend.entity.PlaylistTrack;
import com.soundwave.backend.entity.Review;
import com.soundwave.backend.entity.Track;
import com.soundwave.backend.entity.User;
import com.soundwave.backend.security.SecurityUser;

import java.util.List;
import java.util.Map;

/** Ручные мапперы entity -> DTO. */
public final class Mappers {

    private Mappers() {
    }

    /** Статистика отзывов по треку. */
    public record RatingStats(Double averageRating, Long reviewsCount) {
        public static final RatingStats EMPTY = new RatingStats(null, 0L);
    }

    public static UserSummary toUserSummary(User user) {
        return new UserSummary(user.getId(), user.getUsername(), user.getDisplayName());
    }

    public static UserResponse toUserResponse(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail(),
                user.getDisplayName(), user.getAvatarUrl(), user.getRole().name(), user.getCreatedAt());
    }

    public static UserPublicResponse toUserPublic(User user, SecurityUser viewer) {
        boolean roleVisible = viewer != null
                && (viewer.getId().equals(user.getId()) || "ADMIN".equals(viewer.getRole()));
        String role = roleVisible ? user.getRole().name() : null;
        return new UserPublicResponse(user.getId(), user.getUsername(), user.getDisplayName(),
                user.getAvatarUrl(), user.getCreatedAt(), role);
    }

    public static ArtistSummary toArtistSummary(Artist artist) {
        return new ArtistSummary(artist.getId(), artist.getName());
    }

    public static ArtistResponse toArtistResponse(Artist artist) {
        return new ArtistResponse(artist.getId(), artist.getName(), artist.getBiography(),
                artist.getCountry(), artist.getAvatarUrl(), artist.getCreatedAt());
    }

    public static ArtistDetailResponse toArtistDetail(Artist artist, List<Album> albums) {
        return new ArtistDetailResponse(artist.getId(), artist.getName(), artist.getBiography(),
                artist.getCountry(), artist.getAvatarUrl(), artist.getCreatedAt(),
                albums.stream().map(Mappers::toAlbumResponse).toList());
    }

    public static AlbumSummary toAlbumSummary(Album album) {
        return new AlbumSummary(album.getId(), album.getTitle(), album.getCoverUrl());
    }

    public static AlbumResponse toAlbumResponse(Album album) {
        return new AlbumResponse(album.getId(), album.getTitle(), album.getReleaseDate(),
                album.getCoverUrl(), toArtistSummary(album.getArtist()));
    }

    public static AlbumDetailResponse toAlbumDetail(Album album, List<Track> tracks, Map<Long, RatingStats> stats) {
        return new AlbumDetailResponse(album.getId(), album.getTitle(), album.getReleaseDate(),
                album.getCoverUrl(), toArtistSummary(album.getArtist()),
                tracks.stream().map(t -> toTrackResponse(t, stats.get(t.getId()))).toList());
    }

    public static TrackResponse toTrackResponse(Track track, RatingStats stats) {
        RatingStats effective = stats != null ? stats : RatingStats.EMPTY;
        return new TrackResponse(track.getId(), track.getTitle(), track.getTrackNumber(),
                track.getGenre().name(), track.getDurationSeconds(), track.getAudioUrl(),
                track.getCoverUrl(), track.getPlaysCount(), toAlbumSummary(track.getAlbum()),
                toArtistSummary(track.getAlbum().getArtist()),
                effective.averageRating(), effective.reviewsCount());
    }

    public static PlaylistResponse toPlaylistResponse(Playlist playlist, long tracksCount) {
        return new PlaylistResponse(playlist.getId(), playlist.getTitle(), playlist.getDescription(),
                playlist.getIsPublic(), playlist.getCoverUrl(), toUserSummary(playlist.getUser()),
                tracksCount, playlist.getCreatedAt());
    }

    public static PlaylistDetailResponse toPlaylistDetail(Playlist playlist, List<PlaylistTrack> playlistTracks) {
        return new PlaylistDetailResponse(playlist.getId(), playlist.getTitle(), playlist.getDescription(),
                playlist.getIsPublic(), playlist.getCoverUrl(), toUserSummary(playlist.getUser()),
                playlist.getCreatedAt(),
                playlistTracks.stream().map(Mappers::toPlaylistTrack).toList());
    }

    public static PlaylistTrackResponse toPlaylistTrack(PlaylistTrack playlistTrack) {
        Track track = playlistTrack.getTrack();
        return new PlaylistTrackResponse(track.getId(), track.getTitle(), track.getDurationSeconds(),
                track.getAudioUrl(), track.getCoverUrl(), track.getGenre().name(), playlistTrack.getPosition(),
                toAlbumSummary(track.getAlbum()), toArtistSummary(track.getAlbum().getArtist()));
    }

    public static ReviewResponse toReviewResponse(Review review) {
        return new ReviewResponse(review.getId(), review.getRating(), review.getComment(),
                toUserSummary(review.getUser()), review.getCreatedAt());
    }

    public static HistoryItemResponse toHistoryItem(ListeningHistory history) {
        Track track = history.getTrack();
        return new HistoryItemResponse(history.getId(), history.getListenedAt(), track.getId(),
                track.getTitle(), toAlbumSummary(track.getAlbum()), toArtistSummary(track.getAlbum().getArtist()));
    }
}
