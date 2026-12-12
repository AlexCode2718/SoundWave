"""Форматтеры: длительность, дата, жанры."""
from datetime import datetime

# Русские названия жанров (захардкожены согласно ТЗ, раздел 8.1)
GENRES_RU = {
    "POP": "Поп",
    "ROCK": "Рок",
    "HIP_HOP": "Хип-хоп",
    "ELECTRONIC": "Электроника",
    "JAZZ": "Джаз",
    "CLASSICAL": "Классика",
    "EDM": "EDM",
    "FOLK": "Фолк",
    "OTHER": "Другое",
}


def format_duration(seconds: int | None) -> str:
    """258 -> '4:18'."""
    if seconds is None:
        return ""
    minutes, rest = divmod(int(seconds), 60)
    return f"{minutes}:{rest:02d}"


def format_datetime(value: str | None) -> str:
    """ISO-8601 -> 'дд.мм.гггг чч:мм'."""
    if not value:
        return ""
    try:
        parsed = datetime.fromisoformat(value.replace("Z", "+00:00"))
        return parsed.strftime("%d.%m.%Y %H:%M")
    except ValueError:
        return value


def genre_ru(genre: str | None) -> str:
    if not genre:
        return ""
    return GENRES_RU.get(genre, genre)
