package com.soundwave.web.views;

import com.soundwave.web.api.ApiClient;
import com.soundwave.web.api.ApiCallException;
import com.soundwave.web.api.dto.ApiDtos.AlbumDto;
import com.soundwave.web.api.dto.ApiDtos.PageDto;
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

/** Список альбомов с поиском и пагинацией. */
@Route(value = "albums", layout = MainLayout.class)
@PageTitle("Альбомы — SoundWave")
public class AlbumsView extends PublicView {

    private final ApiClient apiClient;

    private final TextField searchField = new TextField();
    private final VerticalLayout cardsArea = new VerticalLayout();
    private final Span pageInfo = new Span();
    private final Button prevButton = new Button("← Назад");
    private final Button nextButton = new Button("Вперёд →");

    private int currentPage = 0;
    private int totalPages = 1;

    public AlbumsView(WebAuthService auth, ApiClient api, PlayerBar playerBar) {
        super(auth, playerBar);
        this.apiClient = api;

        H2 title = new H2("Альбомы");
        title.addClassName("sw-page-title");
        add(title);

        searchField.setPlaceholder("Поиск по названию…");
        searchField.setClearButtonVisible(true);
        Button searchButton = new Button("Найти", event -> {
            currentPage = 0;
            reload();
        });
        searchButton.addClassName("sw-btn-primary");
        searchField.addKeyPressListener(com.vaadin.flow.component.Key.ENTER, event -> {
            currentPage = 0;
            reload();
        });
        HorizontalLayout searchRow = new HorizontalLayout(searchField, searchButton);
        searchRow.addClassName("sw-filter-bar");
        searchRow.setWidthFull();
        searchRow.setAlignItems(Alignment.BASELINE);
        add(searchRow);

        cardsArea.setWidthFull();
        cardsArea.setPadding(false);
        add(cardsArea);

        prevButton.addClassName("sw-btn-ghost");
        nextButton.addClassName("sw-btn-ghost");
        prevButton.addClickListener(event -> {
            if (currentPage > 0) {
                currentPage--;
                reload();
            }
        });
        nextButton.addClickListener(event -> {
            if (currentPage < totalPages - 1) {
                currentPage++;
                reload();
            }
        });
        HorizontalLayout pagination = new HorizontalLayout(prevButton, pageInfo, nextButton);
        pagination.addClassName("sw-pagination");
        pagination.setWidthFull();
        add(pagination);

        reload();
    }

    private void reload() {
        cardsArea.removeAll();
        try {
            PageDto<AlbumDto> page = apiClient.listAlbums(searchField.getValue(), null, currentPage, 12, null);
            List<AlbumDto> albums = page.content();
            if (albums.isEmpty()) {
                Span empty = new Span("Ничего не найдено.");
                empty.addClassName("sw-empty");
                empty.setWidthFull();
                cardsArea.add(empty);
            } else {
                HorizontalLayout row = new HorizontalLayout();
                row.addClassName("sw-card-grid");
                for (AlbumDto album : albums) {
                    row.add(Cards.albumCard(apiClient, album));
                }
                cardsArea.add(row);
            }
            totalPages = Math.max(page.totalPages(), 1);
            pageInfo.setText("Стр. " + (page.page() + 1) + " из " + totalPages
                    + " (всего " + page.totalElements() + ")");
            prevButton.setEnabled(currentPage > 0);
            nextButton.setEnabled(currentPage < totalPages - 1);
        } catch (ApiCallException e) {
            showError(e);
        }
    }
}