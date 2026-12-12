"""Состояние текущей сессии (токен и пользователь)."""
from dataclasses import dataclass

from src.models.user import User


@dataclass
class Session:
    token: str | None = None
    user: User | None = None

    @property
    def is_authenticated(self) -> bool:
        return self.token is not None

    def clear(self) -> None:
        self.token = None
        self.user = None
