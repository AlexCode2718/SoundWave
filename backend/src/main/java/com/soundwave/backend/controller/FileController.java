package com.soundwave.backend.controller;

import com.soundwave.backend.dto.response.FileUploadResponse;
import com.soundwave.backend.exception.InvalidFileException;
import com.soundwave.backend.service.FileStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Locale;

/** Загрузка файлов: аудиотреки и изображения (обложки, аватары). */
@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
@Tag(name = "Файлы")
public class FileController {

    private final FileStorageService fileStorageService;

    @PostMapping("/upload")
    @Operation(summary = "Загрузить аудиофайл или изображение (требует аутентификации)")
    public FileUploadResponse upload(@RequestParam("file") MultipartFile file) {
        String contentType = file.getContentType() == null
                ? ""
                : file.getContentType().toLowerCase(Locale.ROOT);
        if (contentType.startsWith("image/")) {
            return new FileUploadResponse(fileStorageService.storeImage(file), "image");
        }
        if (contentType.startsWith("audio/")) {
            return new FileUploadResponse(fileStorageService.storeAudio(file), "audio");
        }
        throw new InvalidFileException("Поддерживаются только аудиофайлы и изображения");
    }
}