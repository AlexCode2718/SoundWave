package com.soundwave.backend.service;

import org.springframework.web.multipart.MultipartFile;

/** Хранилище загруженных файлов (аудио и изображения). */
public interface FileStorageService {

    /** Сохранить аудиофайл; возвращает публичный URL (относительный). */
    String storeAudio(MultipartFile file);

    /** Сохранить изображение; возвращает публичный URL (относительный). */
    String storeImage(MultipartFile file);

    /**
     * Best-effort удаление файла на диске, если URL указывает на ранее загруженный
     * файл этого хранилища. Внешние URL и ошибки удаления игнорируются.
     */
    void deleteIfUploaded(String url);
}