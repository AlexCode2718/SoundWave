"""Модели истории прослушиваний."""
from dataclasses import dataclass

from src.models.catalog import AlbumSummary, ArtistSummary


@dataclass
class HistoryItem:
    id: int
    listened_at: str | None = None
    track_id: int | None = None
    title: str | None = None
    album: AlbumSummary | None = None
    artist: ArtistSummary | None = None

    @staticmethod
    def from_dict(data: dict) -> "HistoryItem":
        return HistoryItem(
            id=data["id"],
            listened_at=data.get("listenedAt"),
            track_id=data.get("trackId"),
            title=data.get("title"),
            album=AlbumSummary.from_dict(data.get("album")),
            artist=ArtistSummary.from_dict(data.get("artist")),
        )
