"""Контроллер плейлистов: списки, детальная страница, диалоги создания/редактирования/добавления треков."""
import flet as ft

from src.api.exceptions import ApiError
from src.models.catalog import Track
from src.views.playlist_view import PlaylistDetailView
from src.views.playlists_view import PlaylistsView


class PlaylistController:
    def __init__(self, app) -> None:
        self.app = app
        self._current_playlist_id: int | None = None
        self._playlists_search: str | None = None

    # --- Список плейлистов ---

    def show_playlists(self) -> None:
        self._current_playlist_id = None
        view = PlaylistsView(on_create=self._create_dialog,
                             on_open=self.show_playlist,
                             on_search=self._search)
        self.app.set_content(view.build())
        self._view = view
        self._load()

    def _search(self, search: str | None) -> None:
        self._playlists_search = search
        self._load()

    def _load(self) -> None:
        try:
            page = self.app.api.get_playlists(search=self._playlists_search)
        except ApiError as exc:
            self.app.notify(str(exc))
            return
        self._view.render(page.content, page)
        self.app.page.update()

    # --- Детальная страница ---

    def show_playlist(self, playlist_id: int) -> None:
        self._current_playlist_id = playlist_id
        try:
            detail = self.app.api.get_playlist(playlist_id)
        except ApiError as exc:
            self.app.notify(str(exc))
            return
        user = self.app.session.user
        is_owner = user is not None and detail.owner is not None and detail.owner.id == user.id
        view = PlaylistDetailView(
            on_play_all=lambda tracks: self.app.player.play_queue(tracks),
            on_play=lambda tracks, idx: self.app.player.play_queue(tracks, idx),
            on_reviews=self.app.catalog.show_reviews_dialog,
            on_add_track=lambda: self._add_track_dialog(playlist_id),
            on_remove_track=lambda track: self._remove_track(playlist_id, track),
            on_edit=lambda: self._edit_dialog(detail),
            on_delete=lambda: self._delete_confirm(playlist_id, detail.title),
            on_back=self.show_playlists,
        )
        self.app.set_content(view.build(detail, is_owner))

    def _reload_current(self) -> None:
        if self._current_playlist_id is not None:
            self.show_playlist(self._current_playlist_id)

    # --- Диалоги ---

    def _create_dialog(self) -> None:
        title_field = ft.TextField(label="Название", width=360)
        description_field = ft.TextField(label="Описание", multiline=True, width=360)
        public_checkbox = ft.Checkbox(label="Публичный плейлист", value=False)

        def create(e) -> None:
            title = (title_field.value or "").strip()
            if not title:
                self.app.notify("Введите название плейлиста")
                return
            try:
                playlist = self.app.api.create_playlist(
                    title,
                    (description_field.value or "").strip() or None,
                    bool(public_checkbox.value))
            except ApiError as exc:
                self.app.notify(str(exc))
                return
            self.app.page.pop_dialog()
            self.app.notify("Плейлист создан")
            self.show_playlist(playlist.id)

        dialog = ft.AlertDialog(
            modal=True,
            title=ft.Text("Новый плейлист"),
            content=ft.Column([title_field, description_field, public_checkbox],
                              spacing=10, width=380),
            actions=[
                ft.TextButton("Создать", on_click=create),
                ft.TextButton("Отмена", on_click=lambda e: self.app.page.pop_dialog()),
            ],
        )
        self.app.page.show_dialog(dialog)

    def _edit_dialog(self, detail) -> None:
        title_field = ft.TextField(label="Название", value=detail.title, width=360)
        description_field = ft.TextField(label="Описание",
                                         value=detail.description or "",
                                         multiline=True, width=360)
        public_checkbox = ft.Checkbox(label="Публичный плейлист", value=detail.is_public)

        def save(e) -> None:
            title = (title_field.value or "").strip()
            if not title:
                self.app.notify("Название не может быть пустым")
                return
            try:
                self.app.api.update_playlist(
                    detail.id, title,
                    (description_field.value or "").strip() or None,
                    bool(public_checkbox.value))
            except ApiError as exc:
                self.app.notify(str(exc))
                return
            self.app.page.pop_dialog()
            self.app.notify("Плейлист обновлён")
            self._reload_current()

        dialog = ft.AlertDialog(
            modal=True,
            title=ft.Text("Редактирование плейлиста"),
            content=ft.Column([title_field, description_field, public_checkbox],
                              spacing=10, width=380),
            actions=[
                ft.TextButton("Сохранить", on_click=save),
                ft.TextButton("Отмена", on_click=lambda e: self.app.page.pop_dialog()),
            ],
        )
        self.app.page.show_dialog(dialog)

    def _delete_confirm(self, playlist_id: int, title: str) -> None:
        def delete(e) -> None:
            try:
                self.app.api.delete_playlist(playlist_id)
            except ApiError as exc:
                self.app.notify(str(exc))
                return
            self.app.page.pop_dialog()
            self.app.notify("Плейлист удалён")
            self.show_playlists()

        dialog = ft.AlertDialog(
            modal=True,
            title=ft.Text("Удаление плейлиста"),
            content=ft.Text(f"Удалить плейлист «{title}»? Действие необратимо."),
            actions=[
                ft.TextButton("Удалить", on_click=delete),
                ft.TextButton("Отмена", on_click=lambda e: self.app.page.pop_dialog()),
            ],
        )
        self.app.page.show_dialog(dialog)

    def _add_track_dialog(self, playlist_id: int) -> None:
        search_field = ft.TextField(label="Поиск треков", width=360)
        results = ft.Column(spacing=2, height=300, scroll=ft.ScrollMode.AUTO, width=420)

        def do_search(e=None) -> None:
            results.controls = []
            try:
                page = self.app.api.get_tracks(search=(search_field.value or "").strip() or None,
                                               page=0, size=20, sort="title,asc")
            except ApiError as exc:
                self.app.notify(str(exc))
                return
            if not page.content:
                results.controls.append(ft.Text("Ничего не найдено", italic=True,
                                                color=ft.Colors.WHITE_54))
            for track in page.content:
                artist_name = track.artist.name if track.artist else ""
                results.controls.append(ft.Row([
                    ft.Column([
                        ft.Text(track.title, size=13, weight=ft.FontWeight.BOLD),
                        ft.Text(artist_name, size=11, color=ft.Colors.WHITE_54),
                    ], spacing=0, expand=True),
                    ft.TextButton("Добавить", on_click=lambda e, t=track: self._add_track(playlist_id, t)),
                ], vertical_alignment=ft.CrossAxisAlignment.CENTER))

        search_field.on_submit = do_search

        dialog = ft.AlertDialog(
            modal=True,
            title=ft.Text("Добавить трек в плейлист"),
            content=ft.Column([
                ft.Row([search_field, ft.TextButton("Найти", on_click=do_search)]),
                results,
            ], spacing=10, width=440),
            actions=[ft.TextButton("Закрыть", on_click=lambda e: self.app.page.pop_dialog())],
        )
        self.app.page.show_dialog(dialog)
        do_search()

    def _add_track(self, playlist_id: int, track: Track) -> None:
        try:
            self.app.api.add_playlist_track(playlist_id, track.id)
        except ApiError as exc:
            self.app.notify(str(exc))
            return
        self.app.page.pop_dialog()
        self.app.notify("Трек добавлен в плейлист")
        self._reload_current()

    def _remove_track(self, playlist_id: int, track: Track) -> None:
        try:
            self.app.api.remove_playlist_track(playlist_id, track.id)
        except ApiError as exc:
            self.app.notify(str(exc))
            return
        self.app.notify("Трек убран из плейлиста")
        self._reload_current()
