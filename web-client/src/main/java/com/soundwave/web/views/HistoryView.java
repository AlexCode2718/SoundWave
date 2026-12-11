package com.soundwave.web.views;

import com.soundwave.web.api.ApiClient;
import com.soundwave.web.api.ApiCallException;
import com.soundwave.web.api.dto.ApiDtos.HistoryItemDto;
import com.soundwave.web.api.dto.ApiDtos.PageDto;
import com.soundwave.web.components.Format;
import com.soundwave.web.components.Nav;
import com.soundwave.web.components.PlayerBar;
import com.soundwave.web.layouts.MainLayout;
import com.soundwave.web.security.WebAuthService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/** История прослушиваний с пагинацией. */
@Route(value = "history", layout = MainLayout.class)
@PageTitle("История — SoundWave")
public class HistoryView extends ProtectedView {

    private final ApiClient apiClient;

    private final VerticalLayout listArea = new VerticalLayout();
    private final Span pageInfo = new Span();
    private final Button prevButton = new Button("← Назад");
    private final Button nextButton = new Button("Вперёд →");

    private int currentPage = 0;
    private int totalPages = 1;

    public HistoryView(WebAuthService auth, ApiClient api, PlayerBar playerBar) {
        super(auth, playerBar);
        this.apiClient = api;

        var title = new com.vaadin.flow.component.html.H2("История прослушиваний");
        title.addClassName("sw-page-title");
        add(title);

        listArea.setWidthFull();
        listArea.setPadding(false);
        add(listArea);

        prevButton.addClassName("sw-btn-ghost");
        nextButton.addClassName("sw-btn-ghost");
        prevButton.addClickListener(event -> {
            if (currentPage > 0) {
                currentPage--;
                load();
            }
        });
        nextButton.addClickListener(event -> {
            if (currentPage < totalPages - 1) {
                currentPage++;
                load();
            }
        });
        HorizontalLayout pagination = new HorizontalLayout(prevButton, pageInfo, nextButton);
        pagination.addClassName("sw-pagination");
        pagination.setWidthFull();
        add(pagination);
    }

    @Override
    protected void loadData() {
        currentPage = 0;
        load();
    }

    private void load() {
        listArea.removeAll();
        try {
            PageDto<HistoryItemDto> page = apiClient.getHistory(currentPage, 20);
            if (page.content().isEmpty()) {
                Span empty = new Span("Пока нет прослушиваний. Включите треки!");
                empty.addClassName("sw-empty");
                empty.setWidthFull();
                listArea.add(empty);
            }
            for (HistoryItemDto item : page.content()) {
                HorizontalLayout row = new HorizontalLayout();
                row.addClassName("sw-track-row");
                row.setWidthFull();
                row.setAlignItems(Alignment.CENTER);

                String coverUrl = item.album() != null
                        ? apiClient.resolveMediaUrl(item.album().coverUrl())
                        : null;
                if (coverUrl != null && !coverUrl.isBlank()) {
                    Image cover = new Image(coverUrl, item.title());
                    cover.setWidth("48px");
                    cover.setHeight("48px");
                    cover.getStyle().set("border-radius", "6px");
                    cover.getStyle().set("object-fit", "cover");
                    row.add(cover);
                }

                VerticalLayout info = new VerticalLayout();
                info.setPadding(false);
                info.setSpacing(false);
                info.getStyle().set("flex-grow", "1");
                info.getStyle().set("min-width", "0");
                var titleLink = Nav.link(item.title(),
                        item.album() != null ? "albums/" + item.album().id() : "tracks");
                titleLink.getStyle().set("font-weight", "600");
                Span meta = new Span((item.artist() != null ? item.artist().name() : "")
                        + " · " + Format.dateTime(item.listenedAt()));
                meta.addClassName("sw-track-meta");
                info.add(titleLink, meta);
                row.add(info);

                // клик по всей строке ведёт к альбому трека
                if (item.album() != null) {
                    row.getElement().addEventListener("click", event ->
                            row.getUI().ifPresent(ui -> ui.navigate("albums/" + item.album().id())));
                    row.getStyle().set("cursor", "pointer");
                }

                listArea.add(row);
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