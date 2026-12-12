"""Экран входа."""
from typing import Callable

import flet as ft


class LoginView:
    def __init__(self, on_login: Callable[[str, str], None],
                 on_register: Callable[[], None]) -> None:
        self.on_login = on_login
        self.on_register = on_register

        self.login_field = ft.TextField(label="Логин или email", width=320, autofocus=True)
        self.password_field = ft.TextField(
            label="Пароль", password=True, can_reveal_password=True, width=320,
            on_submit=self._submit)
        self.error_text = ft.Text("", color=ft.Colors.RED_300, size=12)

    def build(self) -> ft.Control:
        return ft.Container(
            expand=True,
            alignment=ft.Alignment.CENTER,
            content=ft.Column([
                ft.Text("SoundWave", size=40, weight=ft.FontWeight.BOLD),
                ft.Text("Вход в сервис", size=16, color=ft.Colors.WHITE_54),
                self.login_field,
                self.password_field,
                self.error_text,
                ft.Row([
                    ft.FilledButton("Войти", on_click=self._submit, width=140),
                    ft.TextButton("Регистрация", on_click=lambda e: self.on_register()),
                ], alignment=ft.MainAxisAlignment.CENTER),
            ], horizontal_alignment=ft.CrossAxisAlignment.CENTER, spacing=12),
        )

    def _submit(self, e) -> None:
        self.error_text.value = ""
        self.on_login((self.login_field.value or "").strip(), self.password_field.value or "")

    def show_error(self, message: str) -> None:
        self.error_text.value = message
