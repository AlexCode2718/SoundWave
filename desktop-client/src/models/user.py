"""Модели пользователя и аутентификации."""
from dataclasses import dataclass


@dataclass
class User:
    id: int
    username: str
    email: str | None = None
    display_name: str | None = None
    avatar_url: str | None = None
    role: str | None = None
    created_at: str | None = None

    @staticmethod
    def from_dict(data: dict) -> "User":
        return User(
            id=data["id"],
            username=data.get("username", ""),
            email=data.get("email"),
            display_name=data.get("displayName"),
            avatar_url=data.get("avatarUrl"),
            role=data.get("role"),
            created_at=data.get("createdAt"),
        )

    @property
    def display(self) -> str:
        return self.display_name or self.username


@dataclass
class AuthResult:
    token: str
    user: User

    @staticmethod
    def from_dict(data: dict) -> "AuthResult":
        return AuthResult(token=data["token"], user=User.from_dict(data["user"]))
