package com.soundwave.web.components;

import com.soundwave.web.api.ApiClient;
import com.soundwave.web.api.ApiCallException;
import com.soundwave.web.api.dto.ApiDtos.TrackDto;
import com.soundwave.web.security.WebAuthService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.spring.annotation.UIScope;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Панель плеера: обложка, название, управление (назад/пауза/вперёд),
 * прогресс с перемоткой и громкость.
 *
 * Сам элемент {@code <audio>} добавляется в корень UI (см. {@link #attachToUi()}),
 * а не в DOM панели: иначе при переходах между страницами элемент удаляется
 * из документа и браузер останавливает воспроизведение.
 */
@Component
@UIScope
public class PlayerBar extends HorizontalLayout {

    public static final String STATE_ATTRIBUTE = "soundwave_player_state";

    private static final String IMAGE_PLACEHOLDER =
            "data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='48' height='48'%3E%3Crect width='48' height='48' rx='6' fill='%23282828'/%3E%3Ctext x='24' y='31' font-size='22' text-anchor='middle' fill='%23b3b3b3'%3E%E2%99%AA%3C/text%3E%3C/svg%3E";

    private final ApiClient apiClient;
    private final WebAuthService authService;

    private final HtmlAudio audio = new HtmlAudio();
    private boolean audioAttached;

    private final Image coverImage = new Image(IMAGE_PLACEHOLDER, "Обложка");
    private final Span titleLabel = new Span("Плеер: трек не выбран");
    private final Span artistLabel = new Span("");
    private final Button prevButton = new Button("⏮");
    private final Button playButton = new Button("▶");
    private final Button nextButton = new Button("⏭");
    private final Span timeLabel = new Span("0:00");
    private final RangeInput progress = new RangeInput(0, 1000, 1);
    private final Span durationLabel = new Span("0:00");
    private final RangeInput volumeSlider = new RangeInput(0, 100, 1);
    private final Span volumeIcon = new Span("🔊");

    /** Длительность текущего трека в секундах (0, если неизвестна). */
    private double durationSeconds;
    /** Последний known-стейт: пауза или остановка. */
    private boolean paused = true;
    /** Чтобы не двигать ползунки под пальцем пользователя во время перемотки. */
    private long lastUserSeekMillis;

    public PlayerBar(ApiClient apiClient, WebAuthService authService) {
        this.apiClient = apiClient;
        this.authService = authService;

        addClassName("sw-player");
        setWidthFull();
        setAlignItems(Alignment.CENTER);
        setSpacing(true);
        getStyle().set("gap", "14px");

        addAttachListener(event -> attachToUi());

        // --- обложка и название ---
        coverImage.setWidth("48px");
        coverImage.setHeight("48px");
        coverImage.getStyle().set("border-radius", "6px");
        coverImage.getStyle().set("object-fit", "cover");

        titleLabel.addClassName("sw-player-title");
        artistLabel.addClassName("sw-player-artist");
        VerticalLayout info = new VerticalLayout(titleLabel, artistLabel);
        info.setPadding(false);
        info.setSpacing(false);
        info.getStyle().set("min-width", "0");

        HorizontalLayout trackInfo = new HorizontalLayout(coverImage, info);
        trackInfo.setAlignItems(Alignment.CENTER);
        trackInfo.getStyle().set("gap", "10px");
        trackInfo.setWidth("260px");
        trackInfo.getStyle().set("flex", "0 0 auto");

        // --- управление ---
        styleControlButton(prevButton, "Предыдущий трек");
        styleControlButton(playButton, "Играть / пауза");
        styleControlButton(nextButton, "Следующий трек");
        playButton.addClassName("sw-player-play");
        prevButton.addClickListener(event -> playPrevious());
        playButton.addClickListener(event -> togglePlayPause());
        nextButton.addClickListener(event -> playNext());

        HorizontalLayout controls = new HorizontalLayout(prevButton, playButton, nextButton);
        controls.setSpacing(true);
        controls.setAlignItems(Alignment.CENTER);
        controls.getStyle().set("flex", "0 0 auto");

        // --- прогресс ---
        timeLabel.addClassName("sw-player-time");
        durationLabel.addClassName("sw-player-time");
        progress.addClassName("sw-player-progress");
        progress.setWidth("100%");

        progress.addValueChangeListener(value -> {
            if (durationSeconds > 0) {
                lastUserSeekMillis = System.currentTimeMillis();
                audio.seek(value / 1000.0 * durationSeconds);
            }
        });

        HorizontalLayout progressRow = new HorizontalLayout(timeLabel, progress, durationLabel);
        progressRow.setAlignItems(Alignment.CENTER);
        progressRow.getStyle().set("gap", "8px");
        progressRow.setFlexGrow(1);
        progressRow.setWidthFull();

        // --- громкость ---
        volumeIcon.addClassName("sw-player-volume-icon");
        volumeSlider.addClassName("sw-player-volume");
        volumeSlider.setWidth("90px");
        volumeSlider.setValue(playerState().getVolume() * 100);
        volumeSlider.addValueChangeListener(value -> {
            double volume = value / 100.0;
            audio.setVolume(volume);
            playerState().setVolume(volume);
            volumeIcon.setText(volume == 0 ? "🔇" : volume < 0.5 ? "🔉" : "🔊");
        });

        HorizontalLayout volumeRow = new HorizontalLayout(volumeIcon, volumeSlider);
        volumeRow.setAlignItems(Alignment.CENTER);
        volumeRow.getStyle().set("gap", "4px");
        volumeRow.getStyle().set("flex", "0 0 auto");

        add(trackInfo, controls, progressRow, volumeRow);

        // --- обработчики аудио ---
        audio.setVolume(playerState().getVolume());
        audio.setOnTick(this::onTick);
        audio.setOnEnded(this::onEnded);
        audio.setOnMediaError(this::onMediaError);
    }

    /** Добавляет элемент {@code <audio>} в корень UI один раз за сессию. */
    public void attachToUi() {
        if (audioAttached) {
            return;
        }
        getUI().ifPresent(ui -> {
            ui.add(audio);
            audioAttached = true;
        });
    }

    // --- Публичное API ---

    /** Играть один трек (очередь из одного элемента). */
    public void playTrack(TrackDto track) {
        if (track == null) {
            return;
        }
        if (!authService.isAuthenticated()) {
            notifyUser("Войдите, чтобы слушать музыку");
            return;
        }
        PlayerState state = playerState();
        state.setQueue(List.of(track), 0);
        loadAndPlay(track);
    }

    /** Играть очередь треков, начиная с указанного индекса. */
    public void playQueue(List<TrackDto> tracks, int startIndex) {
        if (tracks == null || tracks.isEmpty()) {
            return;
        }
        if (!authService.isAuthenticated()) {
            notifyUser("Войдите, чтобы слушать музыку");
            return;
        }
        PlayerState state = playerState();
        state.setQueue(tracks, Math.max(0, Math.min(startIndex, tracks.size() - 1)));
        loadAndPlay(state.current());
    }

    public void playNext() {
        TrackDto next = playerState().next();
        if (next != null) {
            loadAndPlay(next);
        }
    }

    public void playPrevious() {
        TrackDto previous = playerState().previous();
        if (previous != null) {
            loadAndPlay(previous);
        }
    }

    private void togglePlayPause() {
        if (playerState().current() == null) {
            return;
        }
        if (paused) {
            audio.play();
            paused = false;
        } else {
            audio.pause();
            paused = true;
        }
        updatePlayButton();
    }

    private void loadAndPlay(TrackDto track) {
        if (track == null) {
            return;
        }
        String audioUrl = apiClient.resolveAudioUrl(track.audioUrl());
        if (audioUrl == null || audioUrl.isBlank()) {
            notifyUser("У трека нет аудиофайла");
            return;
        }
        paused = false;
        durationSeconds = 0;
        updateTrackInfo(track);
        audio.playSource(audioUrl);
        updatePlayButton();
        registerPlay(track.id());
    }

    // --- Обработчики событий аудио ---

    private void onTick(HtmlAudio.Tick tick) {
        // Пока метаданные не загрузились, элемент сообщает длительность 0 —
        // не затираем ею известное время: иначе длительность «обращается в 0:00»
        if (tick.duration() > 0) {
            durationSeconds = tick.duration();
            durationLabel.setText(Format.duration((int) tick.duration()));
        }
        paused = tick.paused();
        updatePlayButton();

        timeLabel.setText(Format.duration((int) tick.currentTime()));

        // не трогаем ползунок, пока пользователь тянет его вручную
        if (System.currentTimeMillis() - lastUserSeekMillis < 1500) {
            return;
        }
        if (tick.duration() > 0) {
            double fraction = tick.currentTime() / tick.duration();
            progress.setValue(Math.round(Math.min(1, Math.max(0, fraction)) * 1000));
        }
    }

    private void onEnded() {
        // автопереход к следующему треку очереди
        paused = true;
        updatePlayButton();
        playNext();
    }

    private void onMediaError(String message) {
        paused = true;
        updatePlayButton();
        notifyUser("Ошибка воспроизведения: " + message);
    }

    // --- Служебное ---

    /**
     * Фиксирует прослушивание (POST /tracks/{id}/play) в фоне, не блокируя UI.
     * Ошибки фиксации не прерывают воспроизведение.
     */
    private void registerPlay(Long trackId) {
        getUI().ifPresent(ui -> CompletableFuture.runAsync(() -> {
            try {
                ui.access(() -> {
                    try {
                        apiClient.play(trackId);
                    } catch (ApiCallException ignored) {
                        // не прерываем воспроизведение из-за ошибки фиксации
                    }
                });
            } catch (Exception ignored) {
                // UI уже закрыт
            }
        }));
    }

    private void updateTrackInfo(TrackDto track) {
        titleLabel.setText(track.title());
        artistLabel.setText(track.artist() != null ? track.artist().name() : "");
        String coverUrl = track.album() != null
                ? apiClient.resolveMediaUrl(track.album().coverUrl())
                : null;
        coverImage.setSrc(coverUrl != null && !coverUrl.isBlank() ? coverUrl : IMAGE_PLACEHOLDER);
        timeLabel.setText("0:00");
        durationLabel.setText(Format.duration(track.durationSeconds()));
        progress.setValue(0);
    }

    private void updatePlayButton() {
        playButton.setText(paused ? "▶" : "⏸");
        playButton.setTooltipText(paused ? "Играть" : "Пауза");
    }

    private void styleControlButton(Button button, String tooltip) {
        button.addClassName("sw-player-btn");
        button.setTooltipText(tooltip);
    }

    private void notifyUser(String message) {
        Notification.show(message, 3000, Notification.Position.BOTTOM_CENTER);
    }

    private PlayerState playerState() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session == null) {
            return new PlayerState();
        }
        PlayerState state = (PlayerState) session.getAttribute(STATE_ATTRIBUTE);
        if (state == null) {
            state = new PlayerState();
            session.setAttribute(STATE_ATTRIBUTE, state);
        }
        return state;
    }
}