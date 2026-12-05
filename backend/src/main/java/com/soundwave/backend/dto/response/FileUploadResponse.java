package com.soundwave.backend.dto.response;

/** Ответ на загрузку файла: публичный URL и тип ("audio" | "image"). */
public record FileUploadResponse(String url, String kind) {
}