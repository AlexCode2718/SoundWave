package com.soundwave.web.views;

import com.soundwave.web.api.ApiClient;
import com.soundwave.web.api.ApiCallException;
import com.soundwave.web.api.dto.ApiDtos.AlbumDetailDto;
import com.soundwave.web.api.dto.ApiDtos.TrackDto;
import com.soundwave.web.components.Nav;
import com.soundwave.web.components.PlayerBar;
import com.soundwave.web.components.TrackTable;
import com.soundwave.web.layouts.MainLayout;
import com.soundwave.web.security.WebAuthService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.time.format.DateTimeFormatter;
import java.util.List;

/** Страница альбома: обложка, метаданные, трек-лист, «Играть альбом». */
@Route(value = "albums/:albumId", layout = MainLayout.class)
@PageTitle("Альбом — SoundWave")
public class AlbumView extends PublicView implements BeforeEnterObserver {

    private static final DateTimeFormatter YEAR_FORMAT = DateTimeFormatter.ofPattern("yyyy");

    private final ApiClient apiClient;
    private final VerticalLayout content = new VerticalLayout();

    public AlbumView(WebAuthService auth, ApiClient api, PlayerBar playerBar) {
        super(auth, playerBar);
        this.apiClient = api;
        content.setWidthFull();
        content.setPadding(false);
        add(content);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        content.removeAll();
        Long albumId = event.getRouteParameters().get("albumId")
                .map(Long::parseLong).orElse(null);
        if (albumId == null) {
            showError("Некорректный адрес альбома");
            return;
        }
        try {
            AlbumDetailDto album = apiClient.getAlbum(albumId);
            buildHeader(album);

            List<TrackDto> tracks = album.tracks();
            if (tracks.isEmpty()) {
                Span empty = new Span("В альбоме пока нет треков.");
                empty.addClassName("sw-empty");
                empty.setWidthFull();
                content.add(empty);
                return;
            }

            HorizontalLayout actions = new HorizontalLayout();
            actions.getStyle().set("gap", "10px");
            actions.getStyle().set("margin-bottom", "12px");
            Button playAllButton = new Button("▶ Играть альбом", event1 ->
                    playerBar.playQueue(tracks, 0));
            playAllButton.addClassName("sw-btn-primary");
            actions.add(playAllButton);
            content.add(actions);

            content.add(new TrackTable(apiClient, auth, playerBar, tracks));
        } catch (ApiCallException e) {
            showError(e);
        }
    }

    private void buildHeader(AlbumDetailDto album) {
        HorizontalLayout header = new HorizontalLayout();
        header.addClassName("sw-detail-header");
        header.setWidthFull();

        String coverUrl = apiClient.resolveMediaUrl(album.coverUrl());
        if (coverUrl != null && !coverUrl.isBlank()) {
            Image cover = new Image(coverUrl, album.title());
            cover.addClassName("sw-detail-cover");
            header.add(cover);
        } else {
            Span placeholder = new Span("♪");
            placeholder.addClassName("sw-detail-cover-placeholder");
            header.add(placeholder);
        }

        VerticalLayout info = new VerticalLayout();
        info.setPadding(false);
        info.setSpacing(false);

        Span kind = new Span("Альбом");
        kind.addClassName("sw-detail-kind");
        H2 title = new H2(album.title());
        title.addClassName("sw-detail-title");
        title.getStyle().set("margin", "0");
        info.add(kind, title);

        if (album.artist() != null) {
            info.add(Nav.link(album.artist().name(), "artists/" + album.artist().id()));
        }

        StringBuilder meta = new StringBuilder();
        if (album.releaseDate() != null) {
            meta.append(album.releaseDate().format(YEAR_FORMAT));
            long trackCount = album.tracks() != null ? album.tracks().size() : 0;
            meta.append(" · ").append(trackCount).append(" ")
                    .append(pluralTracks(trackCount));
        }
        if (!meta.isEmpty()) {
            Span metaSpan = new Span(meta.toString());
            metaSpan.addClassName("sw-muted");
            info.add(metaSpan);
        }

        header.add(info);
        content.add(header);
    }

    private static String pluralTracks(long count) {
        long mod100 = count % 100;
        long mod10 = count % 10;
        if (mod100 >= 11 && mod100 <= 14) {
            return "треков";
        }
        return switch ((int) mod10) {
            case 1 -> "трек";
            case 2, 3, 4 -> "трека";
            default -> "треков";
        };
    }
}