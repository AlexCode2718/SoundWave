"""Панель плеера (View). Состоянием управляет PlayerController."""
import flet as ft

from src.config import resolve_url
from src.models.catalog import Track


# Шаг кнопок быстрой перемотки, секунд
SKIP_SECONDS = 10


def _ms_to_clock(milliseconds: int) -> str:
    """150000 -> "2:30"."""
    total_seconds = max(0, milliseconds // 1000)
    minutes = total_seconds // 60
    seconds = total_seconds % 60
    return f"{minutes}:{seconds:02d}"


class PlayerBar:
    """Нижняя панель плеера: трек, управление, перемотка, прогресс, громкость."""

    def __init__(self,
                 on_play_pause,
                 on_next,
                 on_previous,
                 on_seek,
                 on_skip,
                 on_volume) -> None:
        self.on_play_pause = on_play_pause
        self.on_next = on_next
        self.on_previous = on_previous
        self.on_seek = on_seek
        self.on_skip = on_skip
        self.on_volume = on_volume
        self._seeking = False
        self._duration_ms = 0

        self.cover = ft.Image(src="", width=48, height=48, visible=False,
                              fit=ft.BoxFit.COVER, border_radius=6)
        self.title = ft.Text("Плеер: трек не выбран", size=14, weight=ft.FontWeight.BOLD,
                             max_lines=1, overflow=ft.TextOverflow.ELLIPSIS)
        self.state_text = ft.Text("", size=12, color=ft.Colors.WHITE_54)
        self.prev_button = ft.IconButton(icon=ft.Icons.SKIP_PREVIOUS, tooltip="Предыдущий трек",
                                         on_click=lambda e: self.on_previous())
        self.back_button = ft.IconButton(icon=ft.Icons.REPLAY_10,
                                         tooltip=f"Назад на {SKIP_SECONDS} секунд",
                                         on_click=lambda e: self.on_skip(-SKIP_SECONDS))
        self.play_button = ft.IconButton(icon=ft.Icons.PLAY_ARROW, tooltip="Играть/Пауза",
                                         on_click=lambda e: self.on_play_pause())
        self.forward_button = ft.IconButton(icon=ft.Icons.FORWARD_10,
                                            tooltip=f"Вперёд на {SKIP_SECONDS} секунд",
                                            on_click=lambda e: self.on_skip(SKIP_SECONDS))
        self.next_button = ft.IconButton(icon=ft.Icons.SKIP_NEXT, tooltip="Следующий трек",
                                         on_click=lambda e: self.on_next())
        self.loading = ft.ProgressRing(width=18, height=18, visible=False)

        self.time_label = ft.Text("0:00", size=12, color=ft.Colors.WHITE_54, width=44,
                                  text_align=ft.TextAlign.RIGHT)
        self.progress = ft.Slider(min=0, max=1000, value=0, disabled=True, expand=True,
                                  on_change_start=self._on_seek_start,
                                  on_change=self._on_seek_drag,
                                  on_change_end=self._on_seek_end)
        self.duration_label = ft.Text("0:00", size=12, color=ft.Colors.WHITE_54, width=44)

        self.volume_icon = ft.Icon(ft.Icons.VOLUME_UP, size=18, color=ft.Colors.WHITE_54)
        self.volume_slider = ft.Slider(min=0, max=100, value=80, width=90,
                                       on_change_end=self._on_volume_change)

    def build(self) -> ft.Control:
        return ft.Container(
            bgcolor="#181818",
            padding=ft.Padding(left=16, top=10, right=16, bottom=10),
            content=ft.Row([
                self.cover,
                ft.Column([self.title, self.state_text], spacing=0, expand=True, tight=True),
                self.loading,
                ft.Row([self.prev_button, self.back_button, self.play_button,
                        self.forward_button, self.next_button], spacing=0),
                self.time_label,
                self.progress,
                self.duration_label,
                self.volume_icon,
                self.volume_slider,
            ], spacing=10, vertical_alignment=ft.CrossAxisAlignment.CENTER),
        )

    # --- Обработчики элементов управления ---

    def _on_seek_start(self, e) -> None:
        self._seeking = True

    def _on_seek_drag(self, e) -> None:
        """Живое превью: показывать целевое время во время перетаскивания ползунка."""
        if not self._seeking:
            return
        self._show_target_time(e.control.value or 0)

    def _on_seek_end(self, e) -> None:
        self._seeking = False
        value = e.control.value or 0
        self._show_target_time(value)
        self.on_seek(value / 1000.0)

    def _show_target_time(self, value: float) -> None:
        """Время, соответствующее позиции ползунка прогресса (0..1000)."""
        if self._duration_ms <= 0:
            return
        self.time_label.value = _ms_to_clock(int(value / 1000.0 * self._duration_ms))
        self.time_label.update()

    def _on_volume_change(self, e) -> None:
        value = e.control.value or 0
        if value == 0:
            self.volume_icon.icon = ft.Icons.VOLUME_OFF
        elif value < 50:
            self.volume_icon.icon = ft.Icons.VOLUME_DOWN
        else:
            self.volume_icon.icon = ft.Icons.VOLUME_UP
        self.on_volume(value / 100.0)

    # --- Обновления из контроллера ---

    def update_track(self, track: Track | None, playing: bool,
                     loading: bool = False) -> None:
        if track is None:
            self.title.value = "Плеер: трек не выбран"
            self.state_text.value = ""
            self.cover.visible = False
        else:
            artist_name = track.artist.name if track.artist else ""
            self.title.value = f"{track.title} — {artist_name}"
            self.state_text.value = "играет" if playing else "пауза"
            cover_url = resolve_url(track.album.cover_url) if track.album else None
            if cover_url:
                self.cover.src = cover_url
                self.cover.visible = True
            else:
                self.cover.visible = False
        self.play_button.icon = ft.Icons.PAUSE if playing else ft.Icons.PLAY_ARROW
        self.loading.visible = loading

    def update_progress(self, position_ms: int, duration_ms: int) -> None:
        """Обновление ползунка прогресса (пропускается во время перемотки пользователем)."""
        if self._seeking:
            return
        if duration_ms > 0:
            self.progress.value = min(1000, position_ms * 1000 // duration_ms)
        self.time_label.value = _ms_to_clock(position_ms)

    def update_duration(self, duration_ms: int) -> None:
        self._duration_ms = duration_ms
        self.duration_label.value = _ms_to_clock(duration_ms)
        # До получения длительности перемотка недоступна
        self.progress.disabled = duration_ms <= 0
        self.back_button.disabled = duration_ms <= 0
        self.forward_button.disabled = duration_ms <= 0