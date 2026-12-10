package com.soundwave.web.api;

/** Ошибка вызова SoundWave API (сетевая или HTTP-ошибка). */
public class ApiCallException extends RuntimeException {

    private final int status;

    public ApiCallException(String message, int status) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }

    public boolean isUnauthorized() {
        return status == 401;
    }
}
