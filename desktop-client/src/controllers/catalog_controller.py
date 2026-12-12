"""Контроллер каталога: главная, треки, альбомы, исполнители, отзывы."""
import flet as ft

from src.api.exceptions import ApiError
from src.models.catalog import Track
from src.views.album_view import AlbumDetailView, AlbumsView
from src.views.artist_view import ArtistDetailView, ArtistsView
from src.views.home_view import HomeView
from src.views.tracks_view import TracksView

PAGE_SIZE = 20


class CatalogController:
    def __init__(self, app) -> None:
        self.app = app
        # Состояние списков (страницы, фильтры)
        self.tracks_page = 0
        self.tracks_search: str | None = None
        self.tracks_genre: str | None = None
        self.albums_page = 0
        self.albums_search: str | None = None
        self.artists_search: str | None = None
        self._tracks_view: TracksView | None = None
        self._albums_view: AlbumsView | None = None
        self._artists_view: ArtistsView | None = None

    # --- Главная ---

    def show_home(self) -> None:
        try:
            top_tracks = self.app.api.top_tracks()
            albums = self.app.api.get_albums(page=0, size=8, sort="release_date,desc").content
            artists = self.app.api.get_artists(page=0, size=50).content
        except ApiError as exc:
            self.app.notify(str(exc))
            return
        view = HomeView(on_play=lambda tracks, idx: self.app.player.play_queue(tracks, idx),
                        on_open_album=self.show_album,
                        on_open_artist=self.show_artist)
        view.render(top_tracks, albums, artists)
        self.app.set_content(view.build())

    # --- Треки ---

    def show_tracks(self) -> None:
        self._tracks_view = TracksView(
            on_search=self._tracks_search,
            on_play=lambda tracks, idx: self.app.player.play_queue(tracks, idx),
            on_reviews=self.show_reviews_dialog,
            on_prev_page=self._tracks_prev,
            on_next_page=self._tracks_next,
        )
        self.app.set_content(self._tracks_view.build())
        self._load_tracks()

    def _tracks_search(self, search: str | None, genre: str | None) -> None:
        self.tracks_page = 0
        self.tracks_search = search
        self.tracks_genre = genre
        self._load_tracks()

    def _tracks_prev(self) -> None:
        if self.tracks_page > 0:
            self.tracks_page -= 1
            self._load_tracks()

    def _tracks_next(self) -> None:
        self.tracks_page += 1
        self._load_tracks()

    def _load_tracks(self) -> None:
        if not self._tracks_view:
            return
        try:
            page = self.app.api.get_tracks(
                search=self.tracks_search, genre=self.tracks_genre,
                page=self.tracks_page, size=PAGE_SIZE, sort="title,asc")
        except ApiError as exc:
            self.app.notify(str(exc))
            return
        self._tracks_view.render(page.content, page)
        self.app.page.update()

    # --- Альбомы ---

    def show_albums(self) -> None:
        self._albums_view = AlbumsView(
            on_search=self._albums_search,
            on_open_album=self.show_album,
            on_prev_page=self._albums_prev,
            on_next_page=self._albums_next,
        )
        self.app.set_content(self._albums_view.build())
        self._load_albums()

    def _albums_search(self, search: str | None) -> None:
        self.albums_page = 0
        self.albums_search = search
        self._load_albums()

    def _albums_prev(self) -> None:
        if self.albums_page > 0:
            self.albums_page -= 1
            self._load_albums()

    def _albums_next(self) -> None:
        self.albums_page += 1
        self._load_albums()

    def _load_albums(self) -> None:
        if not self._albums_view:
            return
        try:
            page = self.app.api.get_albums(search=self.albums_search,
                                           page=self.albums_page, size=12)
        except ApiError as exc:
            self.app.notify(str(exc))
            return
        self._albums_view.render(page.content, page)
        self.app.page.update()

    def show_album(self, album_id: int) -> None:
        try:
            album = self.app.api.get_album(album_id)
        except ApiError as exc:
            self.app.notify(str(exc))
            return
        view = AlbumDetailView(
            on_play_all=lambda tracks: self.app.player.play_queue(tracks),
            on_play=lambda tracks, idx: self.app.player.play_queue(tracks, idx),
            on_reviews=self.show_reviews_dialog,
            on_open_artist=self.show_artist,
            on_back=self.show_albums,
        )
        self.app.set_content(view.build(album))

    # --- Исполнители ---

    def show_artists(self) -> None:
        self._artists_view = ArtistsView(on_search=self._artists_search,
                                         on_open_artist=self.show_artist)
        self.app.set_content(self._artists_view.build())
        self._load_artists()

    def _artists_search(self, search: str | None) -> None:
        self.artists_search = search
        self._load_artists()

    def _load_artists(self) -> None:
        if not self._artists_view:
            return
        try:
            page = self.app.api.get_artists(search=self.artists_search, page=0, size=50)
        except ApiError as exc:
            self.app.notify(str(exc))
            return
        self._artists_view.render(page.content, page)
        self.app.page.update()

    def show_artist(self, artist_id: int) -> None:
        try:
            artist = self.app.api.get_artist(artist_id)
        except ApiError as exc:
            self.app.notify(str(exc))
            return
        view = ArtistDetailView(on_open_album=self.show_album, on_back=self.show_artists)
        self.app.set_content(view.build(artist))

    # --- Отзывы ---

    def show_reviews_dialog(self, track: Track) -> None:
        try:
            reviews_page = self.app.api.get_track_reviews(track.id)
        except ApiError as exc:
            self.app.notify(str(exc))
            return

        review_lines = []
        for review in reviews_page.content:
            author = review.author.display_name if review.author and review.author.display_name \
                else (review.author.username if review.author else "Аноним")
            comment = review.comment or "(без комментария)"
            review_lines.append(ft.Text(f"{review.rating}★ — {author}: {comment}", size=13))

        rating_dropdown = ft.Dropdown(
            label="Оценка", width=140, value="5",
            options=[ft.DropdownOption(key=str(i), text=f"{i} из 5") for i in range(1, 6)])
        comment_field = ft.TextField(label="Комментарий", multiline=True, min_lines=2,
                                     max_lines=4, width=360)

        def submit(e) -> None:
            try:
                self.app.api.create_review(
                    track.id, int(rating_dropdown.value or "5"),
                    (comment_field.value or "").strip() or None)
            except ApiError as exc:
                self.app.notify(str(exc))
                return
            self.app.page.pop_dialog()
            self.app.notify("Спасибо за отзыв!")

        dialog = ft.AlertDialog(
            modal=True,
            title=ft.Text(f"Отзывы: {track.title}"),
            content=ft.Column([
                ft.Text("Отзывов: " + str(reviews_page.total_elements), size=13,
                        color=ft.Colors.WHITE_54),
                ft.Column(review_lines or [ft.Text("Отзывов пока нет", italic=True)],
                          spacing=4, scroll=ft.ScrollMode.AUTO, height=200, width=380),
                ft.Divider(),
                rating_dropdown,
                comment_field,
            ], spacing=10, width=400),
            actions=[
                ft.TextButton("Отправить", on_click=submit),
                ft.TextButton("Закрыть", on_click=lambda e: self.app.page.pop_dialog()),
            ],
        )
        self.app.page.show_dialog(dialog)
