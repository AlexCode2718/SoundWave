"""Корневой контроллер приложения: инициализация, навигация, уведомления."""
import flet as ft

from src import config
from src.api.client import ApiClient
from src.controllers.auth_controller import AuthController
from src.controllers.catalog_controller import CatalogController
from src.controllers.player_controller import PlayerController
from src.controllers.playlist_controller import PlaylistController
from src.controllers.profile_controller import ProfileController
from src.models.session import Session
from src.views.main_scaffold import MainScaffold


class AppController:
    """Связывает страницу Flet, сессию, API-клиент и controllers'ы."""

    def __init__(self, page: ft.Page) -> None:
        self.page = page
        self.session = Session()
        self.api = ApiClient(config.API_BASE_URL, self.session)

        self.player = PlayerController(page, self.api, self)
        self.auth = AuthController(self)
        self.catalog = CatalogController(self)
        self.playlist_controller = PlaylistController(self)
        self.profile = ProfileController(self)

        self.scaffold: MainScaffold | None = None

    def start(self) -> None:
        self.page.title = "SoundWave"
        self.page.theme_mode = ft.ThemeMode.DARK
        self.page.bgcolor = "#121212"
        if self.session.is_authenticated:
            self.show_main()
        else:
            self.auth.show_login()

    # --- Навигация ---

    def show_main(self, initial_index: int = 0) -> None:
        self.scaffold = MainScaffold(on_navigate=self._on_navigate,
                                     player_bar=self.player.player_bar)
        self.page.controls = [self.scaffold.build()]
        self._on_navigate(initial_index)
        self.page.update()

    def _on_navigate(self, index: int) -> None:
        if index == 0:
            self.catalog.show_home()
        elif index == 1:
            self.catalog.show_tracks()
        elif index == 2:
            self.catalog.show_albums()
        elif index == 3:
            self.catalog.show_artists()
        elif index == 4:
            self.playlist_controller.show_playlists()
        elif index == 5:
            self.profile.show_history()
        elif index == 6:
            self.profile.show_profile()

    def set_content(self, control: ft.Control) -> None:
        """Заменяет содержимое Central-области каркаса."""
        if self.scaffold is not None:
            self.scaffold.set_content(control)
            self.page.update()

    # --- Уведомления ---

    def notify(self, message: str) -> None:
        snack_bar = ft.SnackBar(ft.Text(message))
        self.page.overlay.append(snack_bar)
        snack_bar.open = True
        self.page.update()
