"""Модели предметной области (чистые data-классы, без зависимостей от Flet и HTTP)."""
from dataclasses import dataclass, field
from typing import Generic, TypeVar

T = TypeVar("T")


@dataclass
class Page(Generic[T]):
    """Страница пагинированного ответа API."""
    content: list[T] = field(default_factory=list)
    page: int = 0
    size: int = 20
    total_elements: int = 0
    total_pages: int = 1

    @staticmethod
    def parse(data: dict, item_mapper) -> "Page":
        return Page(
            content=[item_mapper(item) for item in data.get("content", [])],
            page=data.get("page", 0),
            size=data.get("size", 20),
            total_elements=data.get("totalElements", 0),
            total_pages=data.get("totalPages", 1),
        )
