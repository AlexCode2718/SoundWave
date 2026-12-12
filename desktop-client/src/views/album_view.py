"""Список альбомов и страница альбома."""
from typing import Callable

import flet as ft

from src.config import resolve_url
from src.models import Page
from src.models.catalog import Album, Track
from src.views.components.track_list import TrackList


class AlbumsView:
    def __init__(self, on_search: Callable[[str | None], None],
                 on_open_album: Callable[[int], None],
                 on_prev_page: Callable[[], None],
                 on_next_page: Callable[[], None]) -> None:
        self.on_open_album = on_open_album
        self.on_prev_page = on_prev_page
        self.on_next_page = on_next_page

        self.search_field = ft.TextField(label="Поиск по названию", width=280,
                                         on_submit=lambda e: self.on_search((e.control.value or "").strip() or None))
        self.cards_area = ft.Column(spacing=10, expand=True, scroll=ft.ScrollMode.AUTO)
        self.page_label = ft.Text("", color=ft.Colors.WHITE_54)
        self.prev_button = ft.IconButton(ft.Icons.CHEVRON_LEFT, on_click=lambda e: self.on_prev_page())
        self.next_button = ft.IconButton(ft.Icons.CHEVRON_RIGHT, on_click=lambda e: self.on_next_page())

    def build(self) -> ft.Control:
        return ft.Column([
            ft.Text("Альбомы", size=28, weight=ft.FontWeight.BOLD),
            ft.Row([self.search_field, ft.FilledButton("Найти", on_click=lambda e: self.on_search((self.search_field.value or "").strip() or None))],
                   spacing=12),
            self.cards_area,
            ft.Row([self.prev_button, self.page_label, self.next_button]),
        ], spacing=12, expand=True)

    def render(self, albums: list[Album], page: Page) -> None:
        self.cards_area.controls = []
        if not albums:
            self.cards_area.controls.append(ft.Text("Ничего не найдено", italic=True,
                                                   color=ft.Colors.WHITE_54))
        for i in range(0, len(albums), 4):
            cards = []
            for album in albums[i:i + 4]:
                cards.append(ft.Container(
                    width=180, bgcolor="#181818", border_radius=8, padding=10, ink=True,
                    on_click=lambda e, a=album: self.on_open_album(a.id),
                    content=ft.Column([
                        ft.Image(src=resolve_url(album.cover_url), width=160, height=160,
                                 fit=ft.BoxFit.COVER, border_radius=6) if album.cover_url
                        else ft.Icon(ft.Icons.ALBUM, size=48),
                        ft.Text(album.title, weight=ft.FontWeight.BOLD, size=13, max_lines=2),
                        ft.Text(album.artist.name if album.artist else "", size=12,
                                color=ft.Colors.WHITE_54),
                    ], spacing=6),
                ))
            self.cards_area.controls.append(ft.Row(cards, spacing=12))
        total_pages = max(page.total_pages, 1)
        self.page_label.value = f"Стр. {page.page + 1} из {total_pages} (всего {page.total_elements})"
        self.prev_button.disabled = page.page <= 0
        self.next_button.disabled = page.page >= total_pages - 1


class AlbumDetailView:
    def __init__(self, on_play_all: Callable[[list[Track]], None],
                 on_play: Callable[[list[Track], int], None],
                 on_reviews: Callable[[Track], None],
                 on_open_artist: Callable[[int], None],
                 on_back: Callable[[], None]) -> None:
        self.on_play_all = on_play_all
        self.on_open_artist = on_open_artist
        self.on_back = on_back
        self._track_list = TrackList(on_play=on_play, on_reviews=on_reviews)

    def build(self, album: Album) -> ft.Control:
        header = ft.Row([
            ft.IconButton(ft.Icons.ARROW_BACK, tooltip="Назад", on_click=lambda e: self.on_back()),
            ft.Image(src=resolve_url(album.cover_url), width=140, height=140,
                     fit=ft.BoxFit.COVER, border_radius=8)
            if album.cover_url else ft.Icon(ft.Icons.ALBUM, size=64),
            ft.Column([
                ft.Text(album.title, size=26, weight=ft.FontWeight.BOLD),
                ft.TextButton(album.artist.name if album.artist else "",
                              on_click=lambda e: self.on_open_artist(album.artist.id) if album.artist else None),
                ft.Text(album.release_date or "", color=ft.Colors.WHITE_54, size=13),
            ], spacing=4),
        ], spacing=16, vertical_alignment=ft.CrossAxisAlignment.START)

        tracks = album.tracks
        actions = []
        if tracks:
            actions.append(ft.FilledButton("Играть альбом", icon=ft.Icons.PLAY_ARROW,
                                           on_click=lambda e: self.on_play_all(tracks)))

        return ft.Column([
            header,
            ft.Row(actions, spacing=12),
            self._track_list.build(tracks),
        ], spacing=14, expand=True, scroll=ft.ScrollMode.AUTO)
