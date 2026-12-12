"""Главная страница: топ треков, новые альбомы, исполнители."""
from typing import Callable

import flet as ft

from src.config import resolve_url
from src.models.catalog import Album, Artist, Track


def _chunk(items: list, size: int) -> list[list]:
    return [items[i:i + size] for i in range(0, len(items), size)]


class HomeView:
    def __init__(self, on_play: Callable[[list[Track], int], None],
                 on_open_album: Callable[[int], None],
                 on_open_artist: Callable[[int], None]) -> None:
        self.on_play = on_play
        self.on_open_album = on_open_album
        self.on_open_artist = on_open_artist

        self.top_container = ft.Column(spacing=2)
        self.albums_container = ft.Column(spacing=8)
        self.artists_container = ft.Row(wrap=True, spacing=12)

    def build(self) -> ft.Control:
        return ft.Column([
            ft.Text("Главная", size=28, weight=ft.FontWeight.BOLD),
            ft.Text("Топ-20 треков", size=18, weight=ft.FontWeight.BOLD),
            self.top_container,
            ft.Text("Новые альбомы", size=18, weight=ft.FontWeight.BOLD),
            self.albums_container,
            ft.Text("Исполнители", size=18, weight=ft.FontWeight.BOLD),
            self.artists_container,
        ], spacing=10, scroll=ft.ScrollMode.AUTO, expand=True)

    def render(self, top_tracks: list[Track], albums: list[Album], artists: list[Artist]) -> None:
        self.top_container.controls = []
        for index, track in enumerate(top_tracks):
            artist_name = track.artist.name if track.artist else ""
            self.top_container.controls.append(ft.Row([
                ft.Text(f"{index + 1}.", width=36, color=ft.Colors.WHITE_54),
                ft.IconButton(ft.Icons.PLAY_ARROW, tooltip="Играть",
                              on_click=lambda e, lst=top_tracks, i=index: self.on_play(lst, i)),
                ft.Column([
                    ft.Text(track.title, weight=ft.FontWeight.BOLD, size=14),
                    ft.Text(artist_name, size=12, color=ft.Colors.WHITE_54),
                ], spacing=0, expand=True),
                ft.Text(f"{track.plays_count or 0} прослуш.", size=12, color=ft.Colors.WHITE_38),
            ], vertical_alignment=ft.CrossAxisAlignment.CENTER, spacing=8))

        self.albums_container.controls = []
        for row_albums in _chunk(albums, 4):
            cards = []
            for album in row_albums:
                cards.append(ft.Container(
                    width=180,
                    bgcolor="#181818",
                    border_radius=8,
                    padding=10,
                    content=ft.Column([
                        ft.Image(src=resolve_url(album.cover_url), width=160, height=160,
                                 fit=ft.BoxFit.COVER, border_radius=6,
                                 error_content=ft.Icon(ft.Icons.ALBUM, size=48))
                        if album.cover_url else ft.Icon(ft.Icons.ALBUM, size=48),
                        ft.Text(album.title, weight=ft.FontWeight.BOLD, size=13, max_lines=2),
                        ft.Text(album.artist.name if album.artist else "", size=12,
                                color=ft.Colors.WHITE_54),
                    ], spacing=6, horizontal_alignment=ft.CrossAxisAlignment.START),
                    on_click=lambda e, a=album: self.on_open_album(a.id),
                    ink=True,
                ))
            self.albums_container.controls.append(ft.Row(cards, spacing=12))

        self.artists_container.controls = []
        for artist in artists:
            self.artists_container.controls.append(ft.Chip(
                label=ft.Text(artist.name),
                on_click=lambda e, ar=artist: self.on_open_artist(ar.id),
            ))
