"""Компонент списка треков."""
from typing import Callable

import flet as ft

from src.models.catalog import Track
from src.utils.format import format_duration, genre_ru


class TrackList:
    """Строит список треков с кнопками «Играть» и «Отзывы»."""

    def __init__(self,
                 on_play: Callable[[list[Track], int], None] | None = None,
                 on_reviews: Callable[[Track], None] | None = None,
                 on_remove: Callable[[Track], None] | None = None):
        self.on_play = on_play
        self.on_reviews = on_reviews
        self.on_remove = on_remove

    def build(self, tracks: list[Track]) -> ft.Control:
        rows: list[ft.Control] = []
        for index, track in enumerate(tracks):
            rows.append(self._row(index, tracks, track))
        if not rows:
            return ft.Text("Список пуст", italic=True, color=ft.Colors.WHITE_54)
        return ft.Column(rows, spacing=2, scroll=ft.ScrollMode.AUTO, expand=True)

    def _row(self, index: int, tracks: list[Track], track: Track) -> ft.Control:
        artist_name = track.artist.name if track.artist else ""
        album_title = track.album.title if track.album else ""
        meta_parts = [part for part in (artist_name, album_title, genre_ru(track.genre),
                                        format_duration(track.duration_seconds)) if part]
        meta = " · ".join(meta_parts)

        controls: list[ft.Control] = [
            ft.Column([
                ft.Text(track.title, weight=ft.FontWeight.BOLD, size=14),
                ft.Text(meta, size=12, color=ft.Colors.WHITE_54),
            ], spacing=0, expand=True),
        ]
        if track.plays_count is not None:
            controls.append(ft.Text(f"{track.plays_count} прослуш.", size=12, color=ft.Colors.WHITE_38))

        if self.on_play:
            # В очередь ставится весь список, начиная с нажатого трека —
            # иначе «предыдущий/следующий трек» некуда листать
            controls.append(ft.IconButton(
                icon=ft.Icons.PLAY_ARROW,
                tooltip="Играть",
                on_click=lambda e, lst=tracks, i=index: self.on_play(lst, i),
            ))
        if self.on_reviews:
            controls.append(ft.IconButton(
                icon=ft.Icons.RATE_REVIEW,
                tooltip="Отзывы",
                on_click=lambda e, t=track: self.on_reviews(t),
            ))
        if self.on_remove:
            controls.append(ft.IconButton(
                icon=ft.Icons.DELETE_OUTLINE,
                tooltip="Убрать из плейлиста",
                icon_color=ft.Colors.RED_300,
                on_click=lambda e, t=track: self.on_remove(t),
            ))

        return ft.Row(controls, vertical_alignment=ft.CrossAxisAlignment.CENTER, spacing=8)
