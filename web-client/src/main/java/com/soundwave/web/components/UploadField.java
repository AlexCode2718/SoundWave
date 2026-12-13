package com.soundwave.web.components;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.ClientCallable;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.server.streams.UploadHandler;

import java.util.function.Consumer;

/**
 * Поле выбора файла для загрузки (изображение или аудио).
 * Файл сразу загружается на сервер Vaadin (стриминговый обработчик в памяти),
 * а в backend API он отправляется при сохранении родительской формы
 * ({@link #getSelected()}).
 *
 * Для аудиофайлов дополнительно определяется длительность прямо в браузере:
 * при выборе файла (событие {@code file-added} у vaadin-upload) или при
 * проверке URL ({@link #probeUrl(String)}) метаданные читаются элементов
 * {@code Audio} и сообщаются на сервер через {@code reportDuration} —
 * форме не нужно вводить длительность вручную.
 */
public class UploadField extends VerticalLayout {

    /** Выбранный пользователем файл. */
    public record SelectedFile(byte[] content, String filename, String contentType) {
    }

    private final Upload upload = new Upload();
    private final Span status = new Span();
    private SelectedFile selected;
    private Consumer<Double> audioDurationListener;

    public UploadField(String label, String... acceptedTypes) {
        setPadding(false);
        setSpacing(false);
        addClassName("sw-upload-field");

        upload.setUploadHandler(UploadHandler.inMemory((metadata, content) -> {
            selected = new SelectedFile(content, metadata.fileName(), metadata.contentType());
            status.setText("Файл выбран: " + metadata.fileName());
        }));
        upload.setUploadButton(new Button("Выбрать файл…"));
        upload.setDropAllowed(true);
        upload.setMaxFiles(1);
        upload.setAutoUpload(true);
        if (acceptedTypes != null && acceptedTypes.length > 0) {
            upload.setAcceptedFileTypes(acceptedTypes);
        }
        upload.addFileRemovedListener(event -> {
            selected = null;
            status.setText("");
        });

        Span caption = new Span(label);
        caption.addClassName("sw-upload-label");
        status.addClassName("sw-upload-status");
        add(caption, upload, status);
    }

    /**
     * Колбэк результата определения длительности: positive-секунды при успехе,
     * отрицательное значение, если метаданные прочитать не удалось.
     */
    public void setAudioDurationListener(Consumer<Double> listener) {
        this.audioDurationListener = listener;
    }

    /**
     * Определяет длительность аудио по URL в браузере (метаданные читаются
     * элементы {@code Audio}); результат придёт в {@link #setAudioDurationListener}.
     */
    public void probeUrl(String url) {
        getElement().executeJs("""
                const audio = new Audio();
                audio.addEventListener('loadedmetadata', () => {
                    report(audio.duration);
                });
                // VBR-файлы: оценка длительности уточняется после буферизации
                audio.addEventListener('durationchange', () => {
                    if (isFinite(audio.duration) && audio.duration > 0) {
                        report(audio.duration);
                    }
                });
                audio.addEventListener('error', () => {
                    report(-1);
                }, { once: true });
                audio.src = $0;
                const report = value => {
                    if (this.$server) {
                        this.$server.reportDuration(value);
                    }
                };
                """, url);
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        // Хук на выбор файла целиком на клиенте: File-объект существует только
        // в браузере, поэтому длительность читается там же и сообщается на сервер.
        // Триггеры: событие file-added у vaadin-upload и change на скрытом input
        // (нативный файловый пикер выставляет files именно на него)
        getElement().executeJs("""
                const mp3Ext = /\\.(mp3|wav|ogg|oga|flac|m4a|aac|webm|opus)$/i;
                const report = value => {
                    if (this.$server) {
                        this.$server.reportDuration(value);
                    }
                };
                const probeFile = file => {
                    // некоторые браузеры отдают mp3 с пустым/чужым MIME —
                    // проверяем и расширение имени файла
                    const isAudio = /^audio\\//.test((file && file.type) || '')
                            || mp3Ext.test((file && file.name) || '');
                    if (!file || !isAudio) {
                        return;
                    }
                    const url = URL.createObjectURL(file);
                    const audio = new Audio();
                    // Для VBR-файлов длительность сначала приходит оценкой,
                    // а потом уточняется событиями durationchange — сообщаем
                    // на сервер каждое уточнение, последним побеждает итоговое
                    audio.addEventListener('loadedmetadata', () => {
                        report(audio.duration);
                    });
                    audio.addEventListener('durationchange', () => {
                        if (isFinite(audio.duration) && audio.duration > 0) {
                            report(audio.duration);
                        }
                    });
                    audio.addEventListener('error', () => {
                        URL.revokeObjectURL(url);
                        report(-1);
                    }, { once: true });
                    audio.src = url;
                };

                const upload = this.querySelector('vaadin-upload');
                if (upload && !upload.__swDurationHook) {
                    upload.__swDurationHook = true;
                    upload.addEventListener('file-added', event => {
                        probeFile(event.detail && event.detail.file);
                    });
                    const input = upload.shadowRoot
                            && upload.shadowRoot.querySelector('input[type=file]');
                    if (input) {
                        input.addEventListener('change', () => {
                            probeFile(input.files && input.files[0]);
                        });
                    }
                }
                """);
    }

    @ClientCallable
    private void reportDuration(double seconds) {
        if (audioDurationListener != null) {
            audioDurationListener.accept(seconds);
        }
    }

    public SelectedFile getSelected() {
        return selected;
    }
}