"""Модели отзывов."""
from dataclasses import dataclass

from src.models.playlist import UserSummary


@dataclass
class Review:
    id: int
    rating: int
    comment: str | None = None
    author: UserSummary | None = None
    created_at: str | None = None

    @staticmethod
    def from_dict(data: dict) -> "Review":
        return Review(
            id=data["id"],
            rating=data.get("rating", 0),
            comment=data.get("comment"),
            author=UserSummary.from_dict(data.get("author")),
            created_at=data.get("createdAt"),
        )
