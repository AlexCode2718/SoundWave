"""История прослушиваний."""
from typing import Callable

import flet as ft

from src.models import Page
from src.models.history import HistoryItem
from src.utils.format import format_datetime


class HistoryView:
    def __init__(self, on_prev_page: Callable[[], None],
                 on_next_page: Callable[[], None]) -> None:
        self.on_prev_page = on_prev_page
        self.on_next_page = on_next_page

        self.list_area = ft.Column(spacing=4, expand=True, scroll=ft.ScrollMode.AUTO)
        self.page_label = ft.Text("", color=ft.Colors.WHITE_54)
        self.prev_button = ft.IconButton(ft.Icons.CHEVRON_LEFT, tooltip="Назад",
                                         on_click=lambda e: self.on_prev_page())
        self.next_button = ft.IconButton(ft.Icons.CHEVRON_RIGHT, tooltip="Вперёд",
                                         on_click=lambda e: self.on_next_page())

    def build(self) -> ft.Control:
        return ft.Column([
            ft.Text("История прослушиваний", size=28, weight=ft.FontWeight.BOLD),
            self.list_area,
            ft.Row([self.prev_button, self.page_label, self.next_button]),
        ], spacing=12, expand=True)

    def render(self, items: list[HistoryItem], page: Page) -> None:
        self.list_area.controls = []
        if not items:
            self.list_area.controls.append(ft.Text("Пока нет прослушиваний — включите треки!",
                                                   italic=True, color=ft.Colors.WHITE_54))
        for item in items:
            artist_name = item.artist.name if item.artist else ""
            self.list_area.controls.append(ft.ListTile(
                leading=ft.Icon(ft.Icons.HISTORY),
                title=ft.Text(item.title or "", weight=ft.FontWeight.BOLD),
                subtitle=ft.Text(f"{artist_name} · {format_datetime(item.listened_at)}",
                                 color=ft.Colors.WHITE_54),
            ))
        total_pages = max(page.total_pages, 1)
        self.page_label.value = f"Стр. {page.page + 1} из {total_pages} (всего {page.total_elements})"
        self.prev_button.disabled = page.page <= 0
        self.next_button.disabled = page.page >= total_pages - 1
