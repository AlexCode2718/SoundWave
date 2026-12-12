"""Страница плейлиста: треки, управление составом (владелец)."""
from typing import Callable

import flet as ft

from src.config import resolve_url
from src.models.catalog import Track
from src.models.playlist import PlaylistDetail, PlaylistTrack


def to_track(item: PlaylistTrack) -> Track:
    """Адаптирует трек из плейлиста к модели Track для общего списка."""
    return Track(
        id=item.track_id,
        title=item.title,
        genre=item.genre,
        duration_seconds=item.duration_seconds,
        audio_url=item.audio_url,
        album=item.album,
        artist=item.artist,
    )


class PlaylistDetailView:
    def __init__(self, on_play_all: Callable[[list[Track]], None],
                 on_play: Callable[[list[Track], int], None],
                 on_reviews: Callable[[Track], None],
                 on_add_track: Callable[[], None],
                 on_remove_track: Callable[[Track], None],
                 on_edit: Callable[[], None],
                 on_delete: Callable[[], None],
                 on_back: Callable[[], None]) -> None:
        self.on_play_all = on_play_all
        self.on_play = on_play
        self.on_reviews = on_reviews
        self.on_add_track = on_add_track
        self.on_remove_track = on_remove_track
        self.on_edit = on_edit
        self.on_delete = on_delete
        self.on_back = on_back

    def build(self, detail: PlaylistDetail, is_owner: bool) -> ft.Control:
        owner_name = detail.owner.display_name if detail.owner else "—"
        cover_url = resolve_url(detail.cover_url)
        header = ft.Row([
            ft.IconButton(ft.Icons.ARROW_BACK, tooltip="Назад", on_click=lambda e: self.on_back()),
            ft.Image(src=cover_url, width=120, height=120, fit=ft.BoxFit.COVER,
                     border_radius=8) if cover_url else ft.Icon(ft.Icons.PLAYLIST_PLAY, size=64),
            ft.Column([
                ft.Text(detail.title, size=26, weight=ft.FontWeight.BOLD),
                ft.Text(f"{'публичный' if detail.is_public else 'личный'} · автор: {owner_name}",
                        color=ft.Colors.WHITE_54, size=13),
                ft.Text(detail.description or "", size=13),
            ], spacing=4),
        ], spacing=16, vertical_alignment=ft.CrossAxisAlignment.START)

        tracks = [to_track(t) for t in detail.tracks]

        actions: list[ft.Control] = []
        if tracks:
            actions.append(ft.FilledButton("Играть всё", icon=ft.Icons.PLAY_ARROW,
                                           on_click=lambda e: self.on_play_all(tracks)))
        if is_owner:
            actions += [
                ft.OutlinedButton("Добавить трек", icon=ft.Icons.ADD,
                                  on_click=lambda e: self.on_add_track()),
                ft.OutlinedButton("Редактировать", icon=ft.Icons.EDIT,
                                  on_click=lambda e: self.on_edit()),
                ft.OutlinedButton("Удалить плейлист", icon=ft.Icons.DELETE,
                                  on_click=lambda e: self.on_delete()),
            ]

        controls: list[ft.Control] = [header, ft.Row(actions, spacing=10, wrap=True)]
        if tracks:
            controls.append(self._build_track_rows(tracks, is_owner))
        else:
            controls.append(ft.Text("В плейлисте пока нет треков", italic=True,
                                    color=ft.Colors.WHITE_54))

        return ft.Column(controls, spacing=14, expand=True, scroll=ft.ScrollMode.AUTO)

    def _build_track_rows(self, tracks: list[Track], is_owner: bool) -> ft.Control:
        rows = []
        for index, track in enumerate(tracks):
            controls: list[ft.Control] = [
                ft.IconButton(ft.Icons.PLAY_ARROW, tooltip="Играть",
                              on_click=lambda e, lst=tracks, i=index: self.on_play(lst, i)),
                ft.IconButton(ft.Icons.RATE_REVIEW, tooltip="Отзывы",
                              on_click=lambda e, t=track: self.on_reviews(t)),
                ft.Column([
                    ft.Text(track.title, weight=ft.FontWeight.BOLD, size=14),
                    ft.Text(track.artist.name if track.artist else "", size=12,
                            color=ft.Colors.WHITE_54),
                ], spacing=0, expand=True),
            ]
            if is_owner:
                controls.append(ft.IconButton(
                    ft.Icons.DELETE_OUTLINE, tooltip="Убрать из плейлиста",
                    icon_color=ft.Colors.RED_300,
                    on_click=lambda e, t=track: self.on_remove_track(t)))
            rows.append(ft.Row(controls, vertical_alignment=ft.CrossAxisAlignment.CENTER, spacing=8))
        return ft.Column(rows, spacing=2)
