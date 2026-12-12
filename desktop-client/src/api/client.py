"""HTTP-клиент SoundWave API на httpx."""
from typing import Any, Callable

import httpx

from src.api.exceptions import ApiError
from src.config import HTTP_TIMEOUT
from src.models import Page
from src.models.catalog import Album, Artist, Track
from src.models.history import HistoryItem
from src.models.playlist import Playlist, PlaylistDetail
from src.models.review import Review
from src.models.session import Session
from src.models.user import AuthResult, User


class ApiClient:
    """Тонкая обёртка над REST API SoundWave."""

    def __init__(self, base_url: str, session: Session):
        self._http = httpx.Client(base_url=base_url, timeout=HTTP_TIMEOUT)
        self._session = session

    def close(self) -> None:
        self._http.close()

    # --- Служебное ---

    def _headers(self) -> dict[str, str]:
        headers = {"Content-Type": "application/json"}
        if self._session.token:
            headers["Authorization"] = f"Bearer {self._session.token}"
        return headers

    def _request(self, method: str, path: str, **kwargs: Any) -> httpx.Response:
        try:
            response = self._http.request(method, path, headers=self._headers(), **kwargs)
        except httpx.HTTPError as exc:
            raise ApiError(f"Сервер недоступен: {exc}") from exc
        if response.status_code >= 400:
            raise ApiError(self._extract_message(response), response.status_code)
        return response

    @staticmethod
    def _extract_message(response: httpx.Response) -> str:
        try:
            data = response.json()
            message = data.get("message")
            if not message:
                return f"Ошибка запроса (HTTP {response.status_code})"
            field_errors = data.get("fieldErrors")
            if isinstance(field_errors, dict) and field_errors:
                parts = "; ".join(f"{key}: {value}" for key, value in field_errors.items())
                return f"{message} ({parts})"
            return message
        except Exception:
            return f"Ошибка запроса (HTTP {response.status_code})"

    @staticmethod
    def _page(data: dict, mapper: Callable[[dict], Any]) -> Page:
        return Page.parse(data, mapper)

    # --- Аутентификация и пользователи ---

    def login(self, login: str, password: str) -> AuthResult:
        response = self._request("POST", "/api/v1/auth/login",
                                 json={"login": login, "password": password})
        return AuthResult.from_dict(response.json())

    def register(self, username: str, email: str, password: str,
                 display_name: str | None = None) -> AuthResult:
        response = self._request("POST", "/api/v1/auth/register",
                                 json={"username": username, "email": email,
                                       "password": password, "displayName": display_name})
        return AuthResult.from_dict(response.json())

    def me(self) -> User:
        response = self._request("GET", "/api/v1/auth/me")
        return User.from_dict(response.json())

    def update_profile(self, display_name: str | None, avatar_url: str | None) -> User:
        response = self._request("PUT", "/api/v1/users/me",
                                 json={"displayName": display_name, "avatarUrl": avatar_url})
        return User.from_dict(response.json())

    def get_history(self, page: int = 0, size: int = 20) -> Page:
        response = self._request("GET", f"/api/v1/users/me/history?page={page}&size={size}")
        return self._page(response.json(), HistoryItem.from_dict)

    # --- Исполнители ---

    def get_artists(self, search: str | None = None, page: int = 0, size: int = 20) -> Page:
        params: dict[str, Any] = {"page": page, "size": size}
        if search:
            params["search"] = search
        response = self._request("GET", "/api/v1/artists", params=params)
        return self._page(response.json(), Artist.from_dict)

    def get_artist(self, artist_id: int) -> Artist:
        response = self._request("GET", f"/api/v1/artists/{artist_id}")
        return Artist.from_dict(response.json())

    # --- Альбомы ---

    def get_albums(self, search: str | None = None, artist_id: int | None = None,
                   page: int = 0, size: int = 20, sort: str | None = None) -> Page:
        params: dict[str, Any] = {"page": page, "size": size}
        if search:
            params["search"] = search
        if artist_id is not None:
            params["artistId"] = artist_id
        if sort:
            params["sort"] = sort
        response = self._request("GET", "/api/v1/albums", params=params)
        return self._page(response.json(), Album.from_dict)

    def get_album(self, album_id: int) -> Album:
        response = self._request("GET", f"/api/v1/albums/{album_id}")
        return Album.from_dict(response.json())

    # --- Треки ---

    def get_tracks(self, search: str | None = None, genre: str | None = None,
                   page: int = 0, size: int = 20, sort: str | None = None) -> Page:
        params: dict[str, Any] = {"page": page, "size": size}
        if search:
            params["search"] = search
        if genre:
            params["genre"] = genre
        if sort:
            params["sort"] = sort
        response = self._request("GET", "/api/v1/tracks", params=params)
        return self._page(response.json(), Track.from_dict)

    def get_track(self, track_id: int) -> Track:
        response = self._request("GET", f"/api/v1/tracks/{track_id}")
        return Track.from_dict(response.json())

    def top_tracks(self) -> list[Track]:
        response = self._request("GET", "/api/v1/tracks/top")
        return [Track.from_dict(item) for item in response.json()]

    def play_track(self, track_id: int) -> None:
        self._request("POST", f"/api/v1/tracks/{track_id}/play")

    # --- Плейлисты ---

    def get_playlists(self, mine: bool | None = None, search: str | None = None,
                      page: int = 0, size: int = 50) -> Page:
        params: dict[str, Any] = {"page": page, "size": size}
        if mine is not None:
            params["mine"] = str(mine).lower()
        if search:
            params["search"] = search
        response = self._request("GET", "/api/v1/playlists", params=params)
        return self._page(response.json(), Playlist.from_dict)

    def create_playlist(self, title: str, description: str | None, is_public: bool) -> Playlist:
        response = self._request("POST", "/api/v1/playlists",
                                 json={"title": title, "description": description,
                                       "isPublic": is_public})
        return Playlist.from_dict(response.json())

    def get_playlist(self, playlist_id: int) -> PlaylistDetail:
        response = self._request("GET", f"/api/v1/playlists/{playlist_id}")
        return PlaylistDetail.from_dict(response.json())

    def update_playlist(self, playlist_id: int, title: str, description: str | None,
                        is_public: bool) -> Playlist:
        response = self._request("PUT", f"/api/v1/playlists/{playlist_id}",
                                 json={"title": title, "description": description,
                                       "isPublic": is_public})
        return Playlist.from_dict(response.json())

    def delete_playlist(self, playlist_id: int) -> None:
        self._request("DELETE", f"/api/v1/playlists/{playlist_id}")

    def add_playlist_track(self, playlist_id: int, track_id: int) -> None:
        self._request("POST", f"/api/v1/playlists/{playlist_id}/tracks/{track_id}")

    def remove_playlist_track(self, playlist_id: int, track_id: int) -> None:
        self._request("DELETE", f"/api/v1/playlists/{playlist_id}/tracks/{track_id}")

    # --- Отзывы ---

    def get_track_reviews(self, track_id: int, page: int = 0, size: int = 50) -> Page:
        response = self._request("GET", f"/api/v1/tracks/{track_id}/reviews?page={page}&size={size}")
        return self._page(response.json(), Review.from_dict)

    def create_review(self, track_id: int, rating: int, comment: str | None) -> Review:
        response = self._request("POST", f"/api/v1/tracks/{track_id}/reviews",
                                 json={"rating": rating, "comment": comment})
        return Review.from_dict(response.json())
