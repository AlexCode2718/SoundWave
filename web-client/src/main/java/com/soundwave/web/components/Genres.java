package com.soundwave.web.components;

import java.util.Map;

/** Русские названия жанров (захардкожены согласно ТЗ, раздел 8.1). */
public final class Genres {

    private static final Map<String, String> RU = Map.ofEntries(
            Map.entry("POP", "Поп"),
            Map.entry("ROCK", "Рок"),
            Map.entry("HIP_HOP", "Хип-хоп"),
            Map.entry("ELECTRONIC", "Электроника"),
            Map.entry("JAZZ", "Джаз"),
            Map.entry("CLASSICAL", "Классика"),
            Map.entry("EDM", "EDM"),
            Map.entry("FOLK", "Фолк"),
            Map.entry("OTHER", "Другое")
    );

    private Genres() {
    }

    public static String ru(String genre) {
        if (genre == null) {
            return "";
        }
        return RU.getOrDefault(genre, genre);
    }

    public static Map<String, String> all() {
        return RU;
    }
}
