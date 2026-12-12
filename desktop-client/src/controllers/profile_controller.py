"""Контроллер профиля и истории прослушиваний."""
import flet as ft

from src.api.exceptions import ApiError
from src.views.history_view import HistoryView
from src.views.profile_view import ProfileView

PAGE_SIZE = 20


class ProfileController:
    def __init__(self, app) -> None:
        self.app = app
        self._history_page = 0
        self._history_view: HistoryView | None = None

    # --- Профиль ---

    def show_profile(self) -> None:
        user = self.app.session.user
        if user is None:
            self.app.auth.show_login()
            return
        view = ProfileView(on_save=self._save_profile, on_logout=self._logout)
        self.app.set_content(view.build(user))

    def _save_profile(self, display_name: str | None, avatar_url: str | None) -> None:
        try:
            updated = self.app.api.update_profile(display_name, avatar_url)
        except ApiError as exc:
            self.app.notify(str(exc))
            return
        self.app.session.user = updated
        self.app.notify("Профиль обновлён")
        self.show_profile()

    def _logout(self) -> None:
        self.app.session.clear()
        self.app.notify("Вы вышли из аккаунта")
        self.app.auth.show_login()

    # --- История ---

    def show_history(self) -> None:
        self._history_page = 0
        self._history_view = HistoryView(on_prev_page=self._history_prev,
                                         on_next_page=self._history_next)
        self.app.set_content(self._history_view.build())
        self._load_history()

    def _history_prev(self) -> None:
        if self._history_page > 0:
            self._history_page -= 1
            self._load_history()

    def _history_next(self) -> None:
        self._history_page += 1
        self._load_history()

    def _load_history(self) -> None:
        if not self._history_view:
            return
        try:
            page = self.app.api.get_history(page=self._history_page, size=PAGE_SIZE)
        except ApiError as exc:
            self.app.notify(str(exc))
            return
        self._history_view.render(page.content, page)
        self.app.page.update()
