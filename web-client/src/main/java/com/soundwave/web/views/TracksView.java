package com.soundwave.web.views;

import com.soundwave.web.api.ApiClient;
import com.soundwave.web.api.ApiCallException;
import com.soundwave.web.api.dto.ApiDtos.PageDto;
import com.soundwave.web.api.dto.ApiDtos.TrackDto;
import com.soundwave.web.components.Genres;
import com.soundwave.web.components.PlayerBar;
import com.soundwave.web.components.TrackTable;
import com.soundwave.web.layouts.MainLayout;
import com.soundwave.web.security.WebAuthService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.util.List;

/** Каталог треков: поиск, фильтры, сортировка, пагинация. */
@Route(value = "tracks", layout = MainLayout.class)
@PageTitle("Треки — SoundWave")
public class TracksView extends PublicView {

    private final ApiClient apiClient;

    private final TextField searchField = new TextField();
    private final ComboBox<String> genreFilter = new ComboBox<>();
    private final ComboBox<String> sortSelect = new ComboBox<>();
    private final VerticalLayout content = new VerticalLayout();
    private final Span pageInfo = new Span();
    private final Button prevButton = new Button("← Назад");
    private final Button nextButton = new Button("Вперёд →");

    private int currentPage = 0;
    private int totalPages = 1;

    public TracksView(WebAuthService auth, ApiClient api, PlayerBar playerBar) {
        super(auth, playerBar);
        this.apiClient = api;

        // таблица треков занимает всю доступную высоту страницы
        addClassName("sw-fill");

        H2 title = new H2("Треки");
        title.addClassName("sw-page-title");
        add(title);

        searchField.setPlaceholder("Поиск по названию…");
        searchField.setClearButtonVisible(true);

        genreFilter.setPlaceholder("Все жанры");
        genreFilter.setClearButtonVisible(true);
        genreFilter.setItems("POP", "ROCK", "HIP_HOP", "ELECTRONIC", "JAZZ", "CLASSICAL", "EDM", "FOLK", "OTHER");
        genreFilter.setItemLabelGenerator(Genres::ru);

        sortSelect.setItems("Название", "Прослушивания", "Длительность");
        sortSelect.setValue("Название");
        sortSelect.setItemLabelGenerator(s -> s);

        Button searchButton = new Button("Найти", event -> {
            currentPage = 0;
            reload();
        });
        searchButton.addClassName("sw-btn-primary");
        searchField.addKeyPressListener(com.vaadin.flow.component.Key.ENTER, event -> {
            currentPage = 0;
            reload();
        });
        genreFilter.addValueChangeListener(event -> {
            currentPage = 0;
            reload();
        });
        sortSelect.addValueChangeListener(event -> {
            currentPage = 0;
            reload();
        });

        HorizontalLayout filters = new HorizontalLayout(searchField, genreFilter, sortSelect, searchButton);
        filters.addClassName("sw-filter-bar");
        filters.setWidthFull();
        filters.setAlignItems(Alignment.BASELINE);
        add(filters);

        content.setWidthFull();
        content.setPadding(false);
        content.addClassName("sw-table-wrap");
        add(content);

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
        content.removeAll();
        try {
            PageDto<TrackDto> page = apiClient.listTracks(
                    searchField.getValue(),
                    genreFilter.getValue(),
                    null,
                    null,
                    currentPage,
                    40,
                    sortParam());
            List<TrackDto> tracks = page.content();
            if (tracks.isEmpty()) {
                Span empty = new Span("Ничего не найдено. Попробуйте изменить запрос.");
                empty.addClassName("sw-empty");
                empty.setWidthFull();
                content.add(empty);
            } else {
                TrackTable table = new TrackTable(apiClient, auth, playerBar, tracks);
                table.setHeightFull();
                content.add(table);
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

    private String sortParam() {
        String value = sortSelect.getValue();
        if ("Прослушивания".equals(value)) {
            return "plays_count,desc";
        }
        if ("Длительность".equals(value)) {
            return "duration_seconds,asc";
        }
        return "title,asc";
    }
}