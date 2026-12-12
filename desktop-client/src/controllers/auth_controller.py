"""Контроллер аутентификации: экраны входа и регистрации."""
from src.api.exceptions import ApiError
from src.views.login_view import LoginView
from src.views.register_view import RegisterView


class AuthController:
    def __init__(self, app) -> None:
        self.app = app
        self._login_view: LoginView | None = None

    def show_login(self) -> None:
        self._login_view = LoginView(on_login=self._login,
                                     on_register=self.app.auth.show_register)
        self.app.page.controls = [self._login_view.build()]
        self.app.page.update()

    def show_register(self) -> None:
        view = RegisterView(on_register=self._register, on_login=self.show_login)
        self.app.page.controls = [view.build()]
        self.app.page.update()

    def _login(self, login: str, password: str) -> None:
        if not login or not password:
            if self._login_view:
                self._login_view.show_error("Введите логин и пароль")
            return
        try:
            result = self.app.api.login(login, password)
        except ApiError as exc:
            if self._login_view:
                self._login_view.show_error(
                    "Неверный логин или пароль" if exc.is_unauthorized else str(exc))
            return
        self.app.session.token = result.token
        self.app.session.user = result.user
        self.app.notify(f"Добро пожаловать, {result.user.display}!")
        self.app.show_main()

    def _register(self, username: str, email: str, password: str,
                  display_name: str | None) -> None:
        try:
            result = self.app.api.register(username, email, password, display_name)
        except ApiError as exc:
            # Ошибку покажем на экране входа — вернёмся на него
            self.show_login()
            if self._login_view:
                self._login_view.show_error(str(exc))
            return
        self.app.session.token = result.token
        self.app.session.user = result.user
        self.app.notify(f"Добро пожаловать, {result.user.display}!")
        self.app.show_main()
