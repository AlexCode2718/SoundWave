package com.soundwave.backend.exception;

/** Некорректный загружаемый файл (тип, размер, имя). */
public class InvalidFileException extends RuntimeException {

    public InvalidFileException(String message) {
        super(message);
    }
}