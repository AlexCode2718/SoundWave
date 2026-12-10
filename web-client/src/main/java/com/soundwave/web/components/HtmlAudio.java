package com.soundwave.web.components;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.ClientCallable;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Tag;

import java.util.function.Consumer;

/**
 * HTML-компонент {@code <audio>}.
 *
 * ВАЖНО: элемент должен быть добавлен в корень UI (а не в router-layout),
 * иначе при переходах между страницами он удаляется из DOM и браузер
 * останавливает воспроизведение. См. {@link PlayerBar#attachToUi()}.
 *
 * Позиция воспроизведения опрашивается клиентским таймером (каждые 500 мс)
 * и передаётся на сервер через {@code @ClientCallable}.
 */
@Tag("audio")
public class HtmlAudio extends Component {

    /** Период опроса позиции, мс. */
    private static final int TICK_INTERVAL_MS = 500;

    /** Состояние воспроизведения, полученное от клиента. */
    public record Tick(double currentTime, double duration, boolean paused) {
    }

    private Consumer<Tick> onTick = tick -> {
    };
    private Runnable onEnded = () -> {
    };
    private Consumer<String> onMediaError = message -> {
    };

    public HtmlAudio() {
        getElement().getStyle().set("display", "none");
        getElement().addEventListener("ended", event -> onEnded.run());
        getElement().addEventListener("error", event ->
                onMediaError.accept("Не удалось загрузить аудио"));
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        startTicker();
    }

    // --- Публичное API ---

    public void setOnTick(Consumer<Tick> listener) {
        this.onTick = listener != null ? listener : tick -> {
        };
    }

    public void setOnEnded(Runnable listener) {
        this.onEnded = listener != null ? listener : () -> {
        };
    }

    public void setOnMediaError(Consumer<String> listener) {
        this.onMediaError = listener != null ? listener : message -> {
        };
    }

    /**
     * Установить источник и начать воспроизведение ОДНИМ JS-вызовом.
     *
     * ВАЖНО: смена src и play() должны выполняться в одном обработчике браузера:
     * при раздельных вызовах play() может отработать до применения нового src
     * (или быть прерван сменой источника) — трек «не переключается».
     */
    public void playSource(String url) {
        getElement().executeJs("""
                const target = new URL($0, document.baseURI).href;
                const current = this.currentSrc ? new URL(this.currentSrc).href : null;
                if (current !== target) {
                    this.src = $0;
                } else {
                    // тот же трек: перемотать в начало, не перегружая источник
                    this.currentTime = 0;
                }
                const p = this.play();
                if (p && p.catch) {
                    p.catch(err => {
                        // AbortError ("play() request was interrupted by a new load
                        // request") — штатная гонка: воспроизведение прервано новым
                        // load()/сменой src/pause(). Уведомление не показываем.
                        if (err && err.name === 'AbortError') {
                            return;
                        }
                        if (this.$server) {
                            this.$server.playFailed(String(err && err.message ? err.message : err));
                        }
                    });
                }
                """, url);
    }

    /** Запустить воспроизведение (с обработкой блокировки автовоспроизведения). */
    public void play() {
        getElement().executeJs("""
                this.play().catch(err => {
                    // AbortError ("play() request was interrupted by a new load
                    // request") — штатная гонка: воспроизведение прервано новым
                    // load()/сменой src/pause(). Уведомление не показываем.
                    if (err && err.name === 'AbortError') {
                        return;
                    }
                    if (this.$server) {
                        this.$server.playFailed(String(err && err.message ? err.message : err));
                    }
                });
                """);
    }

    public void pause() {
        getElement().executeJs("this.pause()");
    }

    /** Перемотка на заданную позицию в секундах. */
    public void seek(double seconds) {
        getElement().executeJs("if (isFinite($0)) { this.currentTime = $0; }", seconds);
    }

    /** Громкость 0.0..1.0. */
    public void setVolume(double volume) {
        getElement().executeJs("this.volume = Math.min(1, Math.max(0, $0))", volume);
    }

    // --- Вызовы с клиента ---

    @ClientCallable
    private void tick(double currentTime, double duration, boolean paused) {
        onTick.accept(new Tick(currentTime, duration, paused));
    }

    @ClientCallable
    private void playFailed(String message) {
        onMediaError.accept(message);
    }

    private void startTicker() {
        getElement().executeJs("""
                const el = this;
                if (el.__soundwaveTicker) {
                    return;
                }
                el.__soundwaveTicker = setInterval(() => {
                    if (!el.$server || !el.currentSrc || el.paused || el.ended) {
                        return;
                    }
                    const duration = isFinite(el.duration) ? el.duration : 0;
                    el.$server.tick(el.currentTime || 0, duration, el.paused);
                }, """ + TICK_INTERVAL_MS + """
                );
                """);
    }
}