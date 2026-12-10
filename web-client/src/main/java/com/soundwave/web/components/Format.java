package com.soundwave.web.components;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;

/** Форматтеры для отображения. */
public final class Format {

    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private Format() {
    }

    /** 258 -> "4:18". */
    public static String duration(Integer seconds) {
        if (seconds == null) {
            return "";
        }
        int minutes = seconds / 60;
        int rest = seconds % 60;
        return minutes + ":" + (rest < 10 ? "0" + rest : String.valueOf(rest));
    }

    public static String dateTime(OffsetDateTime value) {
        return value == null ? "" : DATE_TIME.format(value);
    }

    public static String date(java.time.LocalDate value) {
        return value == null ? "" : value.toString();
    }
}
