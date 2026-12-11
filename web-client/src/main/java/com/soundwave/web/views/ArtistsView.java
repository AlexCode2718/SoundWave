package com.soundwave.web.views;

import com.soundwave.web.api.ApiClient;
import com.soundwave.web.api.ApiCallException;
import com.soundwave.web.api.dto.ApiDtos.ArtistDto;
import com.soundwave.web.components.Cards;
import com.soundwave.web.components.PlayerBar;
import com.soundwave.web.layouts.MainLayout;
import com.soundwave.web.security.WebAuthService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.util.List;

/** Список исполнителей с поиском. */
@Route(value = "artists", layout = MainLayout.class)
@PageTitle("Исполнители — SoundWave")
public class ArtistsView extends PublicView {

    private final ApiClient apiClient;

    private final TextField searchField = new TextField();
    private final VerticalLayout listArea = new VerticalLayout();

    public ArtistsView(WebAuthService auth, ApiClient api, PlayerBar playerBar) {
        super(auth, playerBar);
        this.apiClient = api;

        H2 title = new H2("Исполнители");
        title.addClassName("sw-page-title");
        add(title);

        searchField.setPlaceholder("Поиск по имени…");
        searchField.setClearButtonVisible(true);
        Button searchButton = new Button("Найти", event -> reload());
        searchButton.addClassName("sw-btn-primary");
        searchField.addKeyPressListener(com.vaadin.flow.component.Key.ENTER, event -> reload());

        HorizontalLayout searchRow = new HorizontalLayout(searchField, searchButton);
        searchRow.addClassName("sw-filter-bar");
        searchRow.setWidthFull();
        searchRow.setAlignItems(Alignment.BASELINE);
        add(searchRow);

        listArea.setWidthFull();
        listArea.setPadding(false);
        add(listArea);

        reload();
    }

    private void reload() {
        listArea.removeAll();
        try {
            List<ArtistDto> artists = apiClient.listArtists(searchField.getValue(), 0, 50, "name,asc").content();
            if (artists.isEmpty()) {
                Span empty = new Span("Ничего не найдено.");
                empty.addClassName("sw-empty");
                empty.setWidthFull();
                listArea.add(empty);
                return;
            }
            HorizontalLayout grid = new HorizontalLayout();
            grid.addClassName("sw-card-grid");
            for (ArtistDto artist : artists) {
                grid.add(Cards.artistCard(apiClient, artist));
            }
            listArea.add(grid);
        } catch (ApiCallException e) {
            showError(e);
        }
    }
}