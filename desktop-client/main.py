"""Точка входа desktop-клиента SoundWave (Flet, MVC)."""
import flet as ft

from src.controllers.app_controller import AppController


def main(page: ft.Page) -> None:
    """Создаёт корневой контроллер приложения и запускает его."""
    controller = AppController(page)
    controller.start()


if __name__ == "__main__":
    ft.run(main)
