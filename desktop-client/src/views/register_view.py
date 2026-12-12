"""Экран регистрации."""
from typing import Callable

import flet as ft


class RegisterView:
    def __init__(self, on_register: Callable[[str, str, str, str | None], None],
                 on_login: Callable[[], None]) -> None:
        self.on_register = on_register
        self.on_login = on_login

        self.username_field = ft.TextField(label="Имя пользователя (латиница, 3–50)", width=320)
        self.email_field = ft.TextField(label="Email", width=320)
        self.password_field = ft.TextField(label="Пароль (минимум 4 символа)", password=True,
                                           can_reveal_password=True, width=320)
        self.display_name_field = ft.TextField(label="Отображаемое имя (необязательно)", width=320)
        self.error_text = ft.Text("", color=ft.Colors.RED_300, size=12)

    def build(self) -> ft.Control:
        return ft.Container(
            expand=True,
            alignment=ft.Alignment.CENTER,
            content=ft.Column([
                ft.Text("Регистрация", size=32, weight=ft.FontWeight.BOLD),
                self.username_field,
                self.email_field,
                self.password_field,
                self.display_name_field,
                self.error_text,
                ft.Row([
                    ft.FilledButton("Зарегистрироваться", on_click=self._submit),
                    ft.TextButton("Уже есть аккаунт? Войти", on_click=lambda e: self.on_login()),
                ], alignment=ft.MainAxisAlignment.CENTER),
            ], horizontal_alignment=ft.CrossAxisAlignment.CENTER, spacing=10),
        )

    def _submit(self, e) -> None:
        self.error_text.value = ""
        username = (self.username_field.value or "").strip()
        email = (self.email_field.value or "").strip()
        password = self.password_field.value or ""
        display_name = (self.display_name_field.value or "").strip() or None

        if len(username) < 3 or len(username) > 50:
            self.show_error("Имя пользователя: от 3 до 50 символов")
            return
        if not username.replace("_", "").isalnum() or not username.isascii():
            self.show_error("Имя пользователя: только латиница, цифры и подчёркивание")
            return
        if len(password) < 4:
            self.show_error("Пароль: минимум 4 символа")
            return
        self.on_register(username, email, password, display_name)

    def show_error(self, message: str) -> None:
        self.error_text.value = message
