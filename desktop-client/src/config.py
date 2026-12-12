"""Конфигурация desktop-клиента SoundWave."""
import os

# Базовый URL backend API (можно переопределить переменной окружения SOUNDWAVE_API_URL)
API_BASE_URL = os.environ.get("SOUNDWAVE_API_URL", "http://localhost:8080")

# Размер страницы по умолчанию для списков
PAGE_SIZE = 20

# Таймаут HTTP-запросов, секунд
HTTP_TIMEOUT = 10.0


def resolve_url(url: str | None) -> str | None:
    """Приводит URL медиафайла к абсолютному.

    Загруженные на backend файлы отдаются по относительным путям
    (/api/v1/files/...); для воспроизведения и отображения в Flet
    их нужно разрешить относительно адреса API. Внешние URL (http/https/data:)
    возвращаются как есть.
    """
    if not url:
        return url
    if url.startswith(("http://", "https://", "data:", "file:")):
        return url
    base = API_BASE_URL.rstrip("/")
    return base + (url if url.startswith("/") else "/" + url)