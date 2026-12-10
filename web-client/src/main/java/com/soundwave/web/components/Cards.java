package com.soundwave.web.components;

import com.soundwave.web.api.ApiClient;
import com.soundwave.web.api.dto.ApiDtos.AlbumDto;
import com.soundwave.web.api.dto.ApiDtos.ArtistDto;
import com.soundwave.web.api.dto.ApiDtos.PlaylistDto;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

/** Переиспользуемые карточки каталога (альбом, исполнитель, плейлист). */
public final class Cards {

    private Cards() {
    }

    /** Карточка альбома с обложкой; клик по любой части карточки открывает альбом. */
    public static VerticalLayout albumCard(ApiClient api, AlbumDto album) {
        VerticalLayout card = new VerticalLayout();
        card.addClassName("sw-album-card");
        // Vaadin ставит инлайн width:100% на раскладки — переопределяем через API
        card.setWidth("180px");
        card.setPadding(false);
        card.setSpacing(false);
        card.getElement().addEventListener("click", event ->
                card.getUI().ifPresent(ui -> ui.navigate("albums/" + album.id())));

        card.add(coverOrPlaceholder(api, album.coverUrl(), album.title(), "sw-album-cover"));

        Span title = new Span(album.title());
        title.addClassName("sw-album-title");
        card.add(title);

        if (album.artist() != null) {
            Span artist = new Span(album.artist().name());
            artist.addClassName("sw-album-meta");
            card.add(artist);
        }
        return card;
    }

    /** Карточка исполнителя с аватаром (или заглушкой-инициалом); клик по всей карточке. */
    public static VerticalLayout artistCard(ApiClient api, ArtistDto artist) {
        VerticalLayout card = new VerticalLayout();
        card.addClassName("sw-album-card");
        card.setWidth("180px");
        card.setPadding(false);
        card.setSpacing(false);
        card.setAlignItems(com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment.CENTER);
        card.getElement().addEventListener("click", event ->
                card.getUI().ifPresent(ui -> ui.navigate("artists/" + artist.id())));

        String avatarUrl = api.resolveMediaUrl(artist.avatarUrl());
        if (avatarUrl != null && !avatarUrl.isBlank()) {
            Image avatar = new Image(avatarUrl, artist.name());
            avatar.setWidth("120px");
            avatar.setHeight("120px");
            avatar.getStyle().set("border-radius", "50%");
            avatar.getStyle().set("object-fit", "cover");
            avatar.getStyle().set("background", "#26262e");
            card.add(avatar);
        } else {
            Span placeholder = new Span(initials(artist.name()));
            placeholder.getStyle().set("width", "120px");
            placeholder.getStyle().set("height", "120px");
            placeholder.getStyle().set("border-radius", "50%");
            placeholder.getStyle().set("background", "#26262e");
            placeholder.getStyle().set("display", "flex");
            placeholder.getStyle().set("align-items", "center");
            placeholder.getStyle().set("justify-content", "center");
            placeholder.getStyle().set("font-size", "36px");
            placeholder.getStyle().set("font-weight", "700");
            placeholder.getStyle().set("color", "#a2a2ae");
            card.add(placeholder);
        }

        Span name = new Span(artist.name());
        name.addClassName("sw-album-title");
        name.getStyle().set("text-align", "center");
        card.add(name);

        if (artist.country() != null && !artist.country().isBlank()) {
            Span country = new Span(artist.country());
            country.addClassName("sw-album-meta");
            country.getStyle().set("text-align", "center");
            card.add(country);
        }
        return card;
    }

    /** Карточка плейлиста с обложкой (или градиентной заглушкой); клик по всей карточке. */
    public static VerticalLayout playlistCard(ApiClient api, PlaylistDto playlist) {
        VerticalLayout card = new VerticalLayout();
        card.addClassName("sw-album-card");
        card.setWidth("180px");
        card.setPadding(false);
        card.setSpacing(false);
        card.getElement().addEventListener("click", event ->
                card.getUI().ifPresent(ui -> ui.navigate("playlists/" + playlist.id())));

        String coverUrl = api.resolveMediaUrl(playlist.coverUrl());
        if (coverUrl != null && !coverUrl.isBlank()) {
            Image cover = new Image(coverUrl, playlist.title());
            cover.addClassName("sw-album-cover");
            card.add(cover);
        } else {
            Span placeholder = new Span("♫");
            placeholder.addClassName("sw-album-cover");
            placeholder.getStyle().set("background",
                    "linear-gradient(135deg, #24382b 0%, #1d2438 100%)");
            card.add(placeholder);
        }

        Span title = new Span(playlist.title());
        title.addClassName("sw-album-title");
        card.add(title);

        String visibility = Boolean.TRUE.equals(playlist.isPublic()) ? "публичный" : "личный";
        Span meta = new Span(visibility + " · треков: "
                + (playlist.tracksCount() != null ? playlist.tracksCount() : 0));
        meta.addClassName("sw-album-meta");
        card.add(meta);

        return card;
    }

    /** Обложка или заглушка «нота». */
    private static com.vaadin.flow.component.Component coverOrPlaceholder(
            ApiClient api, String coverUrl, String alt, String className) {
        String resolved = api.resolveMediaUrl(coverUrl);
        if (resolved != null && !resolved.isBlank()) {
            Image cover = new Image(resolved, alt);
            cover.addClassName(className);
            return cover;
        }
        Span placeholder = new Span("♪");
        placeholder.addClassName(className);
        return placeholder;
    }

    private static String initials(String name) {
        if (name == null || name.isBlank()) {
            return "?";
        }
        String trimmed = name.trim();
        StringBuilder result = new StringBuilder();
        result.append(Character.toUpperCase(trimmed.charAt(0)));
        String[] parts = trimmed.split("\\s+");
        if (parts.length > 1) {
            result.append(Character.toUpperCase(parts[1].charAt(0)));
        }
        return result.toString();
    }
}