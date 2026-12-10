package com.soundwave.web.components;

import com.soundwave.web.api.dto.ApiDtos.TrackDto;

import java.util.ArrayList;
import java.util.List;

/**
 * Состояние плеера текущей сессии: очередь, индекс текущего трека, громкость.
 * Хранится в атрибутах VaadinSession и переживает переходы между страницами.
 */
public class PlayerState {

    private final List<TrackDto> queue = new ArrayList<>();
    private int index = -1;
    private double volume = 0.8;

    public void setQueue(List<TrackDto> tracks, int startIndex) {
        queue.clear();
        queue.addAll(tracks);
        index = startIndex;
    }

    public List<TrackDto> getQueue() {
        return queue;
    }

    public int getIndex() {
        return index;
    }

    public TrackDto current() {
        if (index < 0 || index >= queue.size()) {
            return null;
        }
        return queue.get(index);
    }

    public TrackDto next() {
        if (queue.isEmpty()) {
            return null;
        }
        index = (index + 1) % queue.size();
        return current();
    }

    public TrackDto previous() {
        if (queue.isEmpty()) {
            return null;
        }
        index = (index - 1 + queue.size()) % queue.size();
        return current();
    }

    public double getVolume() {
        return volume;
    }

    public void setVolume(double volume) {
        this.volume = Math.min(1, Math.max(0, volume));
    }

    public void clear() {
        queue.clear();
        index = -1;
    }
}