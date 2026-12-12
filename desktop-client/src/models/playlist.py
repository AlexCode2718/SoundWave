"""Модели плейлистов."""
from dataclasses import dataclass, field

from src.models.catalog import AlbumSummary, ArtistSummary
from src.models.user import User


@dataclass
class UserSummary:
    id: int
    username: str
    display_name: str | None = None

    @staticmethod
    def from_dict(data: dict | None) -> "UserSummary | None":
        if not data:
            return None
        return UserSummary(
            id=data["id"],
            username=data.get("username", ""),
            display_name=data.get("displayName"),
        )


@dataclass
class Playlist:
    id: int
    title: str
    description: str | None = None
    is_public: bool = False
    cover_url: str | None = None
    owner: UserSummary | None = None
    tracks_count: int | None = None
    created_at: str | None = None

    @staticmethod
    def from_dict(data: dict) -> "Playlist":
        return Playlist(
            id=data["id"],
            title=data.get("title", ""),
            description=data.get("description"),
            is_public=bool(data.get("isPublic", False)),
            cover_url=data.get("coverUrl"),
            owner=UserSummary.from_dict(data.get("owner")),
            tracks_count=data.get("tracksCount"),
            created_at=data.get("createdAt"),
        )


@dataclass
class PlaylistTrack:
    track_id: int
    title: str
    duration_seconds: int | None = None
    audio_url: str | None = None
    genre: str | None = None
    position: int | None = None
    album: AlbumSummary | None = None
    artist: ArtistSummary | None = None

    @staticmethod
    def from_dict(data: dict) -> "PlaylistTrack":
        return PlaylistTrack(
            track_id=data["trackId"],
            title=data.get("title", ""),
            duration_seconds=data.get("durationSeconds"),
            audio_url=data.get("audioUrl"),
            genre=data.get("genre"),
            position=data.get("position"),
            album=AlbumSummary.from_dict(data.get("album")),
            artist=ArtistSummary.from_dict(data.get("artist")),
        )


@dataclass
class PlaylistDetail:
    id: int
    title: str
    description: str | None = None
    is_public: bool = False
    cover_url: str | None = None
    owner: UserSummary | None = None
    created_at: str | None = None
    tracks: list[PlaylistTrack] = field(default_factory=list)

    @staticmethod
    def from_dict(data: dict) -> "PlaylistDetail":
        return PlaylistDetail(
            id=data["id"],
            title=data.get("title", ""),
            description=data.get("description"),
            is_public=bool(data.get("isPublic", False)),
            cover_url=data.get("coverUrl"),
            owner=UserSummary.from_dict(data.get("owner")),
            created_at=data.get("createdAt"),
            tracks=[PlaylistTrack.from_dict(t) for t in data.get("tracks", [])],
        )
