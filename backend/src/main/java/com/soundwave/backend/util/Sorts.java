package com.soundwave.backend.util;

import org.springframework.data.domain.Sort;

/** Преобразование параметра sort вида "plays_count,desc" в Spring Data Sort. */
public final class Sorts {

    private Sorts() {
    }

    public static Sort toSort(String sort, String defaultProperty) {
        if (sort == null || sort.isBlank()) {
            return Sort.by(defaultProperty);
        }
        String[] parts = sort.split(",", 2);
        String property = toCamelCase(parts[0].trim());
        Sort.Direction direction = parts.length > 1 && "desc".equalsIgnoreCase(parts[1].trim())
                ? Sort.Direction.DESC
                : Sort.Direction.ASC;
        return Sort.by(direction, property);
    }

    private static String toCamelCase(String value) {
        String[] words = value.split("_");
        StringBuilder result = new StringBuilder(words[0].toLowerCase());
        for (int i = 1; i < words.length; i++) {
            if (!words[i].isEmpty()) {
                result.append(Character.toUpperCase(words[i].charAt(0)))
                        .append(words[i].substring(1).toLowerCase());
            }
        }
        return result.toString();
    }
}
