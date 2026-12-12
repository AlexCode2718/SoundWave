"""Список плейлистов: свои и публичные, создание."""
from typing import Callable

import flet as ft

from src.config import resolve_url
from src.models import Page
from src.models.playlist import Playlist


class PlaylistsView:
    def __init__(self, on_create: Callable[[], None],
                 on_open: Callable[[int], None],
                 on_search: Callable[[str | None], None]) -> None:
        self.on_create = on_create
        self.on_open = on_open

        self.search_field = ft.TextField(label="Поиск по названию", width=280,
                                         on_submit=lambda e: self.on_search((e.control.value or "").strip() or None))
        self.list_area = ft.Column(spacing=4, expand=True, scroll=ft.ScrollMode.AUTO)

    def build(self) -> ft.Control:
        return ft.Column([
            ft.Text("Плейлисты", size=28, weight=ft.FontWeight.BOLD),
            ft.Row([
                self.search_field,
                ft.FilledButton("Найти", on_click=lambda e: self.on_search((self.search_field.value or "").strip() or None)),
                ft.FilledButton("Создать плейлист", icon=ft.Icons.ADD, on_click=lambda e: self.on_create()),
            ], spacing=12),
            self.list_area,
        ], spacing=12, expand=True)

    def render(self, playlists: list[Playlist], page: Page) -> None:
        self.list_area.controls = []
        if not playlists:
            self.list_area.controls.append(ft.Text("Плейлистов пока нет", italic=True,
                                                   color=ft.Colors.WHITE_54))
        for playlist in playlists:
            visibility = "публичный" if playlist.is_public else "личный"
            owner_name = playlist.owner.display_name if playlist.owner else "—"
            cover_url = resolve_url(playlist.cover_url)
            leading = (ft.Image(src=cover_url, width=48, height=48, fit=ft.BoxFit.COVER,
                                border_radius=6)
                       if cover_url else ft.Icon(ft.Icons.PLAYLIST_PLAY))
            self.list_area.controls.append(ft.ListTile(
                leading=leading,
                title=ft.Text(playlist.title, weight=ft.FontWeight.BOLD),
                subtitle=ft.Text(f"{visibility} · треков: {playlist.tracks_count or 0} · автор: {owner_name}",
                                 color=ft.Colors.WHITE_54),
                on_click=lambda e, p=playlist: self.on_open(p.id),
            ))
