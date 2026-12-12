"""Доменные исключения API-клиента."""


class ApiError(Exception):
    """Ошибка вызова API (сетевая или HTTP)."""

    def __init__(self, message: str, status: int = -1):
        super().__init__(message)
        self.status = status

    @property
    def is_unauthorized(self) -> bool:
        return self.status == 401
