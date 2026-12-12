"""Список исполнителей и страница исполнителя."""
from typing import Callable

import flet as ft

from src.config import resolve_url
from src.models import Page
from src.models.catalog import Artist


class ArtistsView:
    def __init__(self, on_search: Callable[[str | None], None],
                 on_open_artist: Callable[[int], None]) -> None:
        self.on_open_artist = on_open_artist

        self.search_field = ft.TextField(label="Поиск по имени", width=280,
                                         on_submit=lambda e: self.on_search((e.control.value or "").strip() or None))
        self.list_area = ft.Column(spacing=4, expand=True, scroll=ft.ScrollMode.AUTO)

    def build(self) -> ft.Control:
        return ft.Column([
            ft.Text("Исполнители", size=28, weight=ft.FontWeight.BOLD),
            ft.Row([self.search_field,
                    ft.FilledButton("Найти", on_click=lambda e: self.on_search((self.search_field.value or "").strip() or None))],
                   spacing=12),
            self.list_area,
        ], spacing=12, expand=True)

    def render(self, artists: list[Artist], page: Page) -> None:
        self.list_area.controls = []
        if not artists:
            self.list_area.controls.append(ft.Text("Ничего не найдено", italic=True,
                                                   color=ft.Colors.WHITE_54))
        for artist in artists:
            self.list_area.controls.append(ft.ListTile(
                leading=ft.Icon(ft.Icons.PERSON),
                title=ft.Text(artist.name, weight=ft.FontWeight.BOLD),
                subtitle=ft.Text(artist.country or "", color=ft.Colors.WHITE_54),
                on_click=lambda e, a=artist: self.on_open_artist(a.id),
            ))


class ArtistDetailView:
    def __init__(self, on_open_album: Callable[[int], None], on_back: Callable[[], None]) -> None:
        self.on_open_album = on_open_album
        self.on_back = on_back

    def build(self, artist: Artist) -> ft.Control:
        controls: list[ft.Control] = [
            ft.Row([
                ft.IconButton(ft.Icons.ARROW_BACK, tooltip="Назад", on_click=lambda e: self.on_back()),
                ft.Column([
                    ft.Text(artist.name, size=28, weight=ft.FontWeight.BOLD),
                    ft.Text(artist.country or "", color=ft.Colors.WHITE_54),
                ], spacing=4),
            ], spacing=12),
        ]
        if artist.biography:
            controls.append(ft.Text(artist.biography))
        controls.append(ft.Text("Альбомы", size=18, weight=ft.FontWeight.BOLD))

        if not artist.albums:
            controls.append(ft.Text("У исполнителя пока нет альбомов", italic=True,
                                    color=ft.Colors.WHITE_54))
        else:
            cards = []
            for album in artist.albums:
                cards.append(ft.Container(
                    width=180, bgcolor="#181818", border_radius=8, padding=10, ink=True,
                    on_click=lambda e, a=album: self.on_open_album(a.id),
                    content=ft.Column([
                        ft.Image(src=resolve_url(album.cover_url), width=160, height=160,
                                 fit=ft.BoxFit.COVER, border_radius=6) if album.cover_url
                        else ft.Icon(ft.Icons.ALBUM, size=48),
                        ft.Text(album.title, weight=ft.FontWeight.BOLD, size=13, max_lines=2),
                    ], spacing=6),
                ))
            for i in range(0, len(cards), 4):
                controls.append(ft.Row(cards[i:i + 4], spacing=12))

        return ft.Column(controls, spacing=14, expand=True, scroll=ft.ScrollMode.AUTO)
