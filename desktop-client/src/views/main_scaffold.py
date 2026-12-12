"""Главный каркас: NavigationRail + контейнер контента + панель плеера."""
from typing import Callable

import flet as ft

from src.views.components.player_bar import PlayerBar

DESTINATIONS = [
    (ft.Icons.HOME_OUTLINED, "Главная"),
    (ft.Icons.MUSIC_NOTE_OUTLINED, "Треки"),
    (ft.Icons.ALBUM_OUTLINED, "Альбомы"),
    (ft.Icons.PERSON_OUTLINED, "Исполнители"),
    (ft.Icons.PLAYLIST_PLAY_OUTLINED, "Плейлисты"),
    (ft.Icons.HISTORY_OUTLINED, "История"),
    (ft.Icons.ACCOUNT_CIRCLE_OUTLINED, "Профиль"),
]


class MainScaffold:
    def __init__(self, on_navigate: Callable[[int], None], player_bar: PlayerBar) -> None:
        self.on_navigate = on_navigate
        self.player_bar = player_bar

        self.rail = ft.NavigationRail(
            selected_index=0,
            label_type=ft.NavigationRailLabelType.ALL,
            min_width=80,
            destinations=[
                ft.NavigationRailDestination(icon=icon, label=label)
                for icon, label in DESTINATIONS
            ],
            on_change=self._on_change,
        )
        self.content = ft.Container(expand=True, padding=16)

    def build(self) -> ft.Control:
        return ft.Column([
            ft.Row([self.rail, self.content], expand=True, spacing=0),
            self.player_bar.build(),
        ], expand=True, spacing=0)

    def _on_change(self, e) -> None:
        self.on_navigate(e.control.selected_index)

    def set_selected(self, index: int) -> None:
        self.rail.selected_index = index

    def set_content(self, control: ft.Control) -> None:
        self.content.content = control
