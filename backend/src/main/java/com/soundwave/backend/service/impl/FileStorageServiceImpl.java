package com.soundwave.backend.service.impl;

import com.soundwave.backend.config.UploadProperties;
import com.soundwave.backend.exception.InvalidFileException;
import com.soundwave.backend.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Хранилище загруженных файлов на локальной файловой системе.
 * Имя файла генерируется (UUID), исходное имя используется только для расширения.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileStorageServiceImpl implements FileStorageService {

    private static final Set<String> AUDIO_EXTENSIONS =
            Set.of("mp3", "wav", "ogg", "oga", "flac", "m4a", "aac", "webm");
    private static final Set<String> IMAGE_EXTENSIONS =
            Set.of("jpg", "jpeg", "png", "gif", "webp");

    private final UploadProperties properties;

    @Override
    public String storeAudio(MultipartFile file) {
        return store(file, Kind.AUDIO);
    }

    @Override
    public String storeImage(MultipartFile file) {
        return store(file, Kind.IMAGE);
    }

    @Override
    public void deleteIfUploaded(String url) {
        if (url == null || url.isBlank() || !url.startsWith(properties.getPublicPath() + "/")) {
            return;
        }
        String filename = url.substring(properties.getPublicPath().length() + 1);
        try {
            Path root = rootDir();
            Path target = root.resolve(filename).normalize();
            // защита от path traversal: файл должен остаться внутри корня
            if (!target.startsWith(root)) {
                log.warn("Пропущен подозрительный путь удаляемого файла: {}", url);
                return;
            }
            Files.deleteIfExists(target);
        } catch (IOException e) {
            log.warn("Не удалось удалить загруженный файл {}: {}", url, e.getMessage());
        }
    }

    private String store(MultipartFile file, Kind kind) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("Файл не выбран или пуст");
        }
        String extension = extensionOf(file.getOriginalFilename());
        if (!kind.extensions.contains(extension)) {
            throw new InvalidFileException(kind.label + ": недопустимый формат файла (ожидается "
                    + String.join(", ", kind.extensions.stream().sorted().toList()) + ")");
        }
        String contentType = file.getContentType() == null
                ? ""
                : file.getContentType().toLowerCase(Locale.ROOT);
        if (!contentType.startsWith(kind.contentTypePrefix)) {
            throw new InvalidFileException(kind.label + ": ожидается " + kind.contentTypePrefix + "Content-Type");
        }
        long maxSize = kind == Kind.AUDIO ? properties.getMaxAudioSize() : properties.getMaxImageSize();
        if (file.getSize() > maxSize) {
            throw new InvalidFileException("%s: файл слишком большой (максимум %d МБ)"
                    .formatted(kind.label, maxSize / 1024 / 1024));
        }
        String filename = UUID.randomUUID() + "." + extension;
        try {
            Path root = rootDir();
            Files.createDirectories(root);
            file.transferTo(root.resolve(filename));
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось сохранить файл на диск", e);
        }
        return properties.getPublicPath() + "/" + filename;
    }

    private Path rootDir() {
        return Paths.get(properties.getDir()).toAbsolutePath().normalize();
    }

    private static String extensionOf(String originalFilename) {
        String name = Objects.requireNonNullElse(originalFilename, "");
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            return "";
        }
        return name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private enum Kind {
        AUDIO("Аудиофайл", "audio/", AUDIO_EXTENSIONS),
        IMAGE("Изображение", "image/", IMAGE_EXTENSIONS);

        final String label;
        final String contentTypePrefix;
        final Set<String> extensions;

        Kind(String label, String contentTypePrefix, Set<String> extensions) {
            this.label = label;
            this.contentTypePrefix = contentTypePrefix;
            this.extensions = extensions;
        }
    }
}