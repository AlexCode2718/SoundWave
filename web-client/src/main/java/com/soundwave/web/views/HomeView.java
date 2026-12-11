package com.soundwave.web.views;

import com.soundwave.web.api.ApiClient;
import com.soundwave.web.api.ApiCallException;
import com.soundwave.web.api.dto.ApiDtos.AlbumDto;
import com.soundwave.web.api.dto.ApiDtos.ArtistDto;
import com.soundwave.web.api.dto.ApiDtos.TrackDto;
import com.soundwave.web.components.Cards;
import com.soundwave.web.components.Format;
import com.soundwave.web.components.Genres;
import com.soundwave.web.components.PlayerBar;
import com.soundwave.web.layouts.MainLayout;
import com.soundwave.web.security.WebAuthService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.util.List;

/** Главная: топ треков, новые альбомы, исполнители. */
@Route(value = "", layout = MainLayout.class)
@PageTitle("SoundWave — музыка рядом")
public class HomeView extends PublicView {

    public HomeView(WebAuthService auth, ApiClient api, PlayerBar playerBar) {
        super(auth, playerBar);

        add(buildHero());

        try {
            List<TrackDto> topTracks = api.topTracks();
            if (!topTracks.isEmpty()) {
                H3 topTitle = new H3("Топ-20 треков");
                topTitle.addClassName("sw-section-title");
                add(topTitle);
                int place = 1;
                for (TrackDto track : topTracks) {
                    add(buildTopTrackRow(api, topTracks, track, place++));
                }
            }

            var newAlbums = api.listAlbums(null, null, 0, 6, "release_date,desc");
            if (!newAlbums.content().isEmpty()) {
                H3 albumsTitle = new H3("Новые альбомы");
                albumsTitle.addClassName("sw-section-title");
                add(albumsTitle);
                HorizontalLayout albumsRow = new HorizontalLayout();
                albumsRow.addClassName("sw-card-grid");
                for (AlbumDto album : newAlbums.content()) {
                    albumsRow.add(Cards.albumCard(api, album));
                }
                add(albumsRow);
            }

            var artists = api.listArtists(null, 0, 6, "name,asc");
            if (!artists.content().isEmpty()) {
                H3 artistsTitle = new H3("Исполнители");
                artistsTitle.addClassName("sw-section-title");
                add(artistsTitle);
                HorizontalLayout artistsRow = new HorizontalLayout();
                artistsRow.addClassName("sw-card-grid");
                for (ArtistDto artist : artists.content()) {
                    artistsRow.add(Cards.artistCard(api, artist));
                }
                add(artistsRow);
            }
        } catch (ApiCallException e) {
            showError(e);
        }
    }

    private HorizontalLayout buildHero() {
        HorizontalLayout hero = new HorizontalLayout();
        hero.addClassName("sw-hero");
        hero.setWidthFull();
        hero.setAlignItems(Alignment.CENTER);
        hero.setPadding(false);

        VerticalLayout text = new VerticalLayout();
        text.setPadding(false);
        text.setSpacing(false);
        text.getStyle().set("flex-grow", "1");
        Span title = new Span("SoundWave");
        title.addClassName("sw-hero-title");
        Span subtitle = new Span("Музыка рядом: слушайте треки, собирайте плейлисты и открывайте новых исполнителей.");
        subtitle.addClassName("sw-hero-subtitle");
        text.add(title, subtitle);

        Button tracksButton = new Button("Смотреть треки",
                event -> getUI().ifPresent(ui -> ui.navigate("tracks")));
        tracksButton.addClassName("sw-btn-primary");

        hero.add(text, tracksButton);
        return hero;
    }

    private HorizontalLayout buildTopTrackRow(ApiClient api, List<TrackDto> topTracks,
                                              TrackDto track, int place) {
        HorizontalLayout row = new HorizontalLayout();
        row.addClassName("sw-track-row");
        row.setWidthFull();
        row.setAlignItems(Alignment.CENTER);

        Span index = new Span(String.valueOf(place));
        index.addClassName("sw-track-index");

        String coverUrl = track.album() != null
                ? api.resolveMediaUrl(track.album().coverUrl())
                : null;
        if (coverUrl != null && !coverUrl.isBlank()) {
            Image cover = new Image(coverUrl, track.title());
            cover.setWidth("48px");
            cover.setHeight("48px");
            cover.getStyle().set("border-radius", "6px");
            cover.getStyle().set("object-fit", "cover");
            row.add(cover);
        } else {
            row.add(index);
        }

        // Кнопка ставит в очередь весь топ-20, начиная с нажатого трека
        Button playButton = new Button("▶",
                event -> playerBar.playQueue(topTracks, topTracks.indexOf(track)));
        playButton.addClassName("sw-player-btn");
        playButton.setTooltipText("Играть");
        row.add(playButton);

        VerticalLayout info = new VerticalLayout();
        info.setPadding(false);
        info.setSpacing(false);
        info.getStyle().set("flex-grow", "1");
        info.getStyle().set("min-width", "0");
        Span title = new Span(track.title());
        title.addClassName("sw-track-title");
        Span meta = new Span(metaText(track));
        meta.addClassName("sw-track-meta");
        info.add(title, meta);
        row.add(info);

        Span plays = new Span(track.playsCount() + " прослушиваний");
        plays.addClassName("sw-track-meta");
        row.add(plays);
        return row;
    }

    private String metaText(TrackDto track) {
        String artistName = track.artist() != null ? track.artist().name() : "";
        return artistName + " · " + Genres.ru(track.genre()) + " · "
                + Format.duration(track.durationSeconds());
    }
}