package com.soundwave.backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Настройки хранения загруженных файлов (app.upload.*). */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.upload")
public class UploadProperties {

    /** Каталог на диске для загруженных файлов. */
    private String dir = "uploads";

    /** Публичный URL-префикс, по которому файлы отдаются наружу. */
    private String publicPath = "/api/v1/files";

    /** Максимальный размер аудиофайла, байт (по умолчанию 50 МБ). */
    private long maxAudioSize = 50L * 1024 * 1024;

    /** Максимальный размер изображения, байт (по умолчанию 5 МБ). */
    private long maxImageSize = 5L * 1024 * 1024;
}