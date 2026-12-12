"""Контроллер плеера: очередь, воспроизведение через flet-audio, запись прослушиваний."""
import asyncio

import flet as ft
import flet_audio as fta
from flet_audio import AudioState

from src.api.client import ApiClient
from src.api.exceptions import ApiError
from src.config import resolve_url
from src.models.catalog import Track
from src.views.components.player_bar import PlayerBar


class PlayerController:
    """Управляет аудио-сервисом Flet и панелью плеера.

    ВАЖНО: ссылка на fta.Audio хранится в атрибуте контроллера —
    Flet удаляет сервисы без живых Python-ссылок.
    """

    def __init__(self, page: ft.Page, api: ApiClient, app) -> None:
        self.page = page
        self.api = api
        self.app = app

        self.queue: list[Track] = []
        self.index = -1
        self.playing = False
        self.position_ms = 0
        self.duration_ms = 0
        self.volume = 0.8

        self.player_bar = PlayerBar(on_play_pause=self.toggle_play_pause,
                                    on_next=self.play_next,
                                    on_previous=self.play_previous,
                                    on_seek=self.seek,
                                    on_skip=self.skip,
                                    on_volume=self.set_volume)

        self.audio = fta.Audio(
            autoplay=False,
            volume=self.volume,
            release_mode=fta.ReleaseMode.STOP,
            on_state_change=self._on_state_change,
            on_position_change=self._on_position_change,
            on_duration_change=self._on_duration_change,
            on_loaded=lambda e: self._on_loaded(),
        )
        page.services.append(self.audio)

    # --- Публичные методы (синхронные обёртки над async) ---

    def play_single(self, track: Track) -> None:
        """Играть один трек (очередь из одного элемента)."""
        self.page.run_task(self._play_single_async, track)

    def play_queue(self, tracks: list[Track], start: int = 0) -> None:
        """Играть очередь треков, начиная с указанного индекса."""
        self.page.run_task(self._play_queue_async, tracks, start)

    def toggle_play_pause(self) -> None:
        if self.index < 0:
            return
        self.page.run_task(self._toggle_async)

    def play_next(self) -> None:
        if not self.queue:
            return
        self.page.run_task(self._next_async)

    def play_previous(self) -> None:
        if not self.queue:
            return
        self.page.run_task(self._previous_async)

    def seek(self, fraction: float) -> None:
        """Перемотка на долю длительности трека (0..1)."""
        if self.duration_ms <= 0:
            return
        fraction = min(1.0, max(0.0, fraction))
        self._seek_to(int(fraction * self.duration_ms))

    def skip(self, delta_seconds: int) -> None:
        """Перемотка на delta_seconds секунд от текущей позиции (знак имеет значение)."""
        if self.duration_ms <= 0:
            return
        self._seek_to(self.position_ms + int(delta_seconds * 1000))

    def _seek_to(self, position_ms: int) -> None:
        """Общая реализация перемотки: клампы, мгновенное обновление UI, audio.seek."""
        position_ms = min(self.duration_ms, max(0, position_ms))
        self.position_ms = position_ms
        # Мгновенная обратная связь пользователю; событие позиции от аудио-сервиса придёт позже
        self.player_bar.update_progress(position_ms, self.duration_ms)
        self.page.update()
        self.page.run_task(self._seek_async, position_ms)

    def set_volume(self, value: float) -> None:
        """Громкость 0..1."""
        self.volume = min(1.0, max(0.0, value))
        self.page.run_task(self._set_volume_async)

    # --- Асинхронная реализация ---

    async def _play_single_async(self, track: Track) -> None:
        self.queue = [track]
        self.index = 0
        await self._play_current()

    async def _play_queue_async(self, tracks: list[Track], start: int) -> None:
        self.queue = list(tracks)
        self.index = max(0, min(start, len(tracks) - 1)) if tracks else -1
        await self._play_current()

    async def _play_current(self) -> None:
        if not (0 <= self.index < len(self.queue)):
            return
        track = self.queue[self.index]
        audio_url = resolve_url(track.audio_url)
        if not audio_url:
            self.app.notify("У трека нет аудиофайла")
            return

        self.position_ms = 0
        self.duration_ms = 0
        self.player_bar.update_track(track, playing=True, loading=True)
        self.page.update()

        # ВАЖНО: изменение src отправляется на frontend только после update(),
        # иначе play() отработает со старым источником.
        self.audio.src = audio_url
        self.page.update()
        try:
            await self.audio.play()
        except Exception:
            self.playing = False
            self.player_bar.update_track(track, playing=False, loading=False)
            self.app.notify("Не удалось воспроизвести трек")
            return

        self.playing = True
        self.player_bar.update_track(track, playing=True, loading=False)
        self.page.update()

        # Фиксируем прослушивание в фоне (не блокируя воспроизведение и UI)
        if self.app.session.is_authenticated:
            self.page.run_task(self._register_play, track.id)

    async def _register_play(self, track_id: int) -> None:
        try:
            await asyncio.to_thread(self.api.play_track, track_id)
        except ApiError:
            # Ошибка фиксации прослушивания не прерывает воспроизведение
            pass

    async def _toggle_async(self) -> None:
        try:
            if self.playing:
                await self.audio.pause()
                self.playing = False
            else:
                # resume() продолжит с паузы, а не начнёт заново
                await self.audio.resume()
                self.playing = True
        except Exception:
            return
        self._update_bar_state()

    async def _next_async(self) -> None:
        if not self.queue:
            return
        self.index = (self.index + 1) % len(self.queue)
        await self._play_current()

    async def _previous_async(self) -> None:
        if not self.queue:
            return
        self.index = (self.index - 1) % len(self.queue)
        await self._play_current()

    async def _seek_async(self, position_ms: int) -> None:
        try:
            # ВАЖНО: audio.seek ждёт ft.Duration (или целое число миллисекунд);
            # дробные секунды интерпретируются неверно, перемотка «не срабатывает»
            await self.audio.seek(ft.Duration(milliseconds=position_ms))
        except Exception:
            pass

    async def _set_volume_async(self) -> None:
        try:
            self.audio.volume = self.volume
            self.page.update()
        except Exception:
            pass

    # --- Обработчики событий аудио ---

    def _on_state_change(self, e) -> None:
        state = getattr(e, "state", None)
        if state == AudioState.COMPLETED:
            self.page.run_task(self._next_async)
        elif state == AudioState.PAUSED:
            self.playing = False
            self._update_bar_state()
        elif state == AudioState.PLAYING:
            self.playing = True
            self._update_bar_state()

    def _on_position_change(self, e) -> None:
        position_ms = getattr(e, "position", None)
        if position_ms is None:
            return
        self.position_ms = int(position_ms)
        self.player_bar.update_progress(self.position_ms, self.duration_ms)
        self.page.update()

    def _on_duration_change(self, e) -> None:
        duration = getattr(e, "duration", None)
        # Событие может нести как ft.Duration, так и число миллисекунд
        if isinstance(duration, ft.Duration):
            duration_ms = duration.in_milliseconds
        else:
            try:
                duration_ms = int(float(duration))
            except (TypeError, ValueError):
                return
        self.duration_ms = duration_ms
        self.player_bar.update_duration(self.duration_ms)
        self.page.update()

    def _on_loaded(self) -> None:
        if 0 <= self.index < len(self.queue):
            self.player_bar.update_track(self.queue[self.index], playing=self.playing,
                                         loading=False)
            self.page.update()

    def _update_bar_state(self) -> None:
        if 0 <= self.index < len(self.queue):
            self.player_bar.update_track(self.queue[self.index], playing=self.playing)
            self.page.update()