"""Профиль пользователя."""
from typing import Callable

import flet as ft

from src.models.user import User
from src.utils.format import format_datetime


class ProfileView:
    def __init__(self, on_save: Callable[[str | None, str | None], None],
                 on_logout: Callable[[], None]) -> None:
        self.on_save = on_save
        self.on_logout = on_logout

        self.display_name_field = ft.TextField(label="Отображаемое имя", width=360)
        self.avatar_field = ft.TextField(label="URL аватара", width=360)
        self.info_area = ft.Column(spacing=6)

    def build(self, user: User) -> ft.Control:
        self.display_name_field.value = user.display_name or ""
        self.avatar_field.value = user.avatar_url or ""
        self.info_area.controls = [
            ft.Text(f"Логин: {user.username}", size=14),
            ft.Text(f"Email: {user.email or '—'}", size=14),
            ft.Text(f"Роль: {user.role or '—'}", size=14),
            ft.Text(f"Регистрация: {format_datetime(user.created_at)}", size=14,
                    color=ft.Colors.WHITE_54),
        ]
        return ft.Column([
            ft.Text("Профиль", size=28, weight=ft.FontWeight.BOLD),
            self.info_area,
            ft.Divider(),
            self.display_name_field,
            self.avatar_field,
            ft.Row([
                ft.FilledButton("Сохранить", icon=ft.Icons.SAVE,
                                on_click=lambda e: self.on_save(
                                    (self.display_name_field.value or "").strip() or None,
                                    (self.avatar_field.value or "").strip() or None)),
                ft.OutlinedButton("Выйти", icon=ft.Icons.LOGOUT,
                                  on_click=lambda e: self.on_logout()),
            ], spacing=12),
        ], spacing=14, expand=True, scroll=ft.ScrollMode.AUTO)
