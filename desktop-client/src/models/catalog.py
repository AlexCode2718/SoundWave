"""Модели каталога: исполнители, альбомы, треки."""
from dataclasses import dataclass, field

GENRES = ["POP", "ROCK", "HIP_HOP", "ELECTRONIC", "JAZZ", "CLASSICAL", "EDM", "FOLK", "OTHER"]


@dataclass
class ArtistSummary:
    id: int
    name: str

    @staticmethod
    def from_dict(data: dict | None) -> "ArtistSummary | None":
        if not data:
            return None
        return ArtistSummary(id=data["id"], name=data.get("name", ""))


@dataclass
class AlbumSummary:
    id: int
    title: str
    cover_url: str | None = None

    @staticmethod
    def from_dict(data: dict | None) -> "AlbumSummary | None":
        if not data:
            return None
        return AlbumSummary(
            id=data["id"],
            title=data.get("title", ""),
            cover_url=data.get("coverUrl"),
        )


@dataclass
class Artist:
    id: int
    name: str
    biography: str | None = None
    country: str | None = None
    avatar_url: str | None = None
    created_at: str | None = None
    albums: list["Album"] = field(default_factory=list)

    @staticmethod
    def from_dict(data: dict) -> "Artist":
        return Artist(
            id=data["id"],
            name=data.get("name", ""),
            biography=data.get("biography"),
            country=data.get("country"),
            avatar_url=data.get("avatarUrl"),
            created_at=data.get("createdAt"),
            albums=[Album.from_dict(a) for a in data.get("albums", [])],
        )


@dataclass
class Album:
    id: int
    title: str
    release_date: str | None = None
    cover_url: str | None = None
    artist: ArtistSummary | None = None
    tracks: list["Track"] = field(default_factory=list)

    @staticmethod
    def from_dict(data: dict) -> "Album":
        return Album(
            id=data["id"],
            title=data.get("title", ""),
            release_date=data.get("releaseDate"),
            cover_url=data.get("coverUrl"),
            artist=ArtistSummary.from_dict(data.get("artist")),
            tracks=[Track.from_dict(t) for t in data.get("tracks", [])],
        )


@dataclass
class Track:
    id: int
    title: str
    track_number: int | None = None
    genre: str | None = None
    duration_seconds: int | None = None
    audio_url: str | None = None
    plays_count: int | None = None
    album: AlbumSummary | None = None
    artist: ArtistSummary | None = None
    average_rating: float | None = None
    reviews_count: int | None = None

    @staticmethod
    def from_dict(data: dict) -> "Track":
        return Track(
            id=data["id"],
            title=data.get("title", ""),
            track_number=data.get("trackNumber"),
            genre=data.get("genre"),
            duration_seconds=data.get("durationSeconds"),
            audio_url=data.get("audioUrl"),
            plays_count=data.get("playsCount"),
            album=AlbumSummary.from_dict(data.get("album")),
            artist=ArtistSummary.from_dict(data.get("artist")),
            average_rating=data.get("averageRating"),
            reviews_count=data.get("reviewsCount"),
        )
