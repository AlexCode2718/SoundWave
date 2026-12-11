package com.soundwave.web.views;

import com.soundwave.web.api.ApiClient;
import com.soundwave.web.api.ApiCallException;
import com.soundwave.web.api.dto.ApiDtos.ArtistDetailDto;
import com.soundwave.web.components.Cards;
import com.soundwave.web.components.PlayerBar;
import com.soundwave.web.layouts.MainLayout;
import com.soundwave.web.security.WebAuthService;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/** Страница исполнителя: биография и альбомы. */
@Route(value = "artists/:artistId", layout = MainLayout.class)
@PageTitle("Исполнитель — SoundWave")
public class ArtistView extends PublicView implements BeforeEnterObserver {

    private final ApiClient apiClient;
    private final VerticalLayout content = new VerticalLayout();

    public ArtistView(WebAuthService auth, ApiClient api, PlayerBar playerBar) {
        super(auth, playerBar);
        this.apiClient = api;
        content.setWidthFull();
        content.setPadding(false);
        add(content);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        content.removeAll();
        Long artistId = event.getRouteParameters().get("artistId")
                .map(Long::parseLong).orElse(null);
        if (artistId == null) {
            showError("Некорректный адрес исполнителя");
            return;
        }
        try {
            ArtistDetailDto artist = apiClient.getArtist(artistId);

            HorizontalLayout header = new HorizontalLayout();
            header.addClassName("sw-detail-header");
            header.setWidthFull();

            String avatarUrl = apiClient.resolveMediaUrl(artist.avatarUrl());
            if (avatarUrl != null && !avatarUrl.isBlank()) {
                Image avatar = new Image(avatarUrl, artist.name());
                avatar.addClassName("sw-detail-cover");
                avatar.getStyle().set("border-radius", "50%");
                header.add(avatar);
            } else {
                Span placeholder = new Span("♪");
                placeholder.addClassName("sw-detail-cover-placeholder");
                placeholder.getStyle().set("border-radius", "50%");
                header.add(placeholder);
            }

            VerticalLayout info = new VerticalLayout();
            info.setPadding(false);
            info.setSpacing(false);
            Span kind = new Span("Исполнитель");
            kind.addClassName("sw-detail-kind");
            H2 name = new H2(artist.name());
            name.addClassName("sw-detail-title");
            name.getStyle().set("margin", "0");
            info.add(kind, name);
            if (artist.country() != null && !artist.country().isBlank()) {
                Span country = new Span("Страна: " + artist.country());
                country.addClassName("sw-muted");
                info.add(country);
            }
            header.add(info);
            content.add(header);

            if (artist.biography() != null && !artist.biography().isBlank()) {
                Span biography = new Span(artist.biography());
                biography.getStyle().set("white-space", "pre-line");
                biography.getStyle().set("max-width", "800px");
                content.add(biography);
            }

            H3 albumsTitle = new H3("Альбомы");
            albumsTitle.addClassName("sw-section-title");
            content.add(albumsTitle);
            if (artist.albums().isEmpty()) {
                Span empty = new Span("У исполнителя пока нет альбомов.");
                empty.addClassName("sw-empty");
                empty.setWidthFull();
                content.add(empty);
                return;
            }
            HorizontalLayout albumsRow = new HorizontalLayout();
            albumsRow.addClassName("sw-card-grid");
            artist.albums().forEach(album -> albumsRow.add(Cards.albumCard(apiClient, album)));
            content.add(albumsRow);
        } catch (ApiCallException e) {
            showError(e);
        }
    }
}