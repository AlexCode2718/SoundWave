"""Каталог треков: поиск, фильтр по жанру, пагинация."""
from typing import Callable

import flet as ft

from src.models import Page
from src.models.catalog import GENRES, Track
from src.utils.format import genre_ru
from src.views.components.track_list import TrackList


class TracksView:
    def __init__(self, on_search: Callable[[str | None, str | None], None],
                 on_play: Callable[[list[Track], int], None],
                 on_reviews: Callable[[Track], None],
                 on_prev_page: Callable[[], None],
                 on_next_page: Callable[[], None]) -> None:
        self.on_search = on_search
        self.on_prev_page = on_prev_page
        self.on_next_page = on_next_page

        self.search_field = ft.TextField(
            label="Поиск по названию", width=280,
            on_submit=lambda e: self._search())
        self.genre_dropdown = ft.Dropdown(
            label="Жанр", width=180,
            options=[ft.DropdownOption(key="", text="Все жанры")] +
                    [ft.DropdownOption(key=g, text=genre_ru(g)) for g in GENRES],
            value="",
            on_select=lambda e: self._search())
        self.list_area = ft.Column(expand=True, spacing=2)
        self.page_label = ft.Text("", color=ft.Colors.WHITE_54)
        self.prev_button = ft.IconButton(ft.Icons.CHEVRON_LEFT, tooltip="Назад",
                                         on_click=lambda e: self.on_prev_page())
        self.next_button = ft.IconButton(ft.Icons.CHEVRON_RIGHT, tooltip="Вперёд",
                                         on_click=lambda e: self.on_next_page())

        track_list = TrackList(on_play=on_play, on_reviews=on_reviews)
        self._track_list = track_list

    def build(self) -> ft.Control:
        return ft.Column([
            ft.Text("Треки", size=28, weight=ft.FontWeight.BOLD),
            ft.Row([
                self.search_field,
                self.genre_dropdown,
                ft.FilledButton("Найти", on_click=lambda e: self._search()),
            ], spacing=12, vertical_alignment=ft.CrossAxisAlignment.CENTER),
            self.list_area,
            ft.Row([self.prev_button, self.page_label, self.next_button],
                   vertical_alignment=ft.CrossAxisAlignment.CENTER),
        ], spacing=12, expand=True)

    def _search(self) -> None:
        genre = self.genre_dropdown.value or None
        self.on_search((self.search_field.value or "").strip() or None, genre)

    def render(self, tracks: list[Track], page: Page) -> None:
        self.list_area.controls = [self._track_list.build(tracks)] if tracks else [
            ft.Text("Ничего не найдено", italic=True, color=ft.Colors.WHITE_54)]
        total_pages = max(page.total_pages, 1)
        self.page_label.value = f"Стр. {page.page + 1} из {total_pages} (всего {page.total_elements})"
        self.prev_button.disabled = page.page <= 0
        self.next_button.disabled = page.page >= total_pages - 1
