package com.soundwave.web.views;

import com.soundwave.web.api.ApiClient;
import com.soundwave.web.api.ApiCallException;
import com.soundwave.web.api.dto.ApiDtos.FileUploadDto;
import com.soundwave.web.api.dto.ApiDtos.PlaylistDetailDto;
import com.soundwave.web.api.dto.ApiDtos.PlaylistRequest;
import com.soundwave.web.api.dto.ApiDtos.TrackDto;
import com.soundwave.web.components.Nav;
import com.soundwave.web.components.PlayerBar;
import com.soundwave.web.components.TrackTable;
import com.soundwave.web.components.UploadField;
import com.soundwave.web.layouts.MainLayout;
import com.soundwave.web.security.WebAuthService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.util.List;

/** Страница плейлиста: треки, управление составом, «Играть всё». */
@Route(value = "playlists/:playlistId", layout = MainLayout.class)
@PageTitle("Плейлист — SoundWave")
public class PlaylistView extends ProtectedView implements BeforeEnterObserver {

    private static final String[] IMAGE_TYPES = {
            "image/png", "image/jpeg", "image/gif", "image/webp"
    };

    private final ApiClient apiClient;
    private final VerticalLayout content = new VerticalLayout();

    private Long playlistId;
    private PlaylistDetailDto playlist;
    private boolean owner;

    public PlaylistView(WebAuthService auth, ApiClient api, PlayerBar playerBar) {
        super(auth, playerBar);
        this.apiClient = api;
        content.setWidthFull();
        content.setPadding(false);
        add(content);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        content.removeAll();
        playlistId = event.getRouteParameters().get("playlistId")
                .map(Long::parseLong).orElse(null);
        if (playlistId == null) {
            showError("Некорректный адрес плейлиста");
            return;
        }
        load();
    }

    @Override
    protected void loadData() {
        // вызывается из beforeEnter после проверки аутентификации
    }

    private void load() {
        try {
            playlist = apiClient.getPlaylist(playlistId);
        } catch (ApiCallException e) {
            showError(e);
            return;
        }
        owner = playlist.owner() != null && auth.getUser() != null
                && playlist.owner().id().equals(auth.getUser().id());

        buildHeader();

        List<TrackDto> tracks = playlist.tracks().stream()
                .map(pt -> new TrackDto(pt.trackId(), pt.title(), null, pt.genre(),
                        pt.durationSeconds(), pt.audioUrl(), pt.coverUrl(), null,
                        pt.album(), pt.artist(), null, null))
                .toList();

        HorizontalLayout actions = new HorizontalLayout();
        actions.getStyle().set("gap", "10px");
        actions.getStyle().set("margin-bottom", "12px");
        actions.setWrap(true);

        if (!tracks.isEmpty()) {
            Button playAllButton = new Button("▶ Играть всё", event -> playerBar.playQueue(tracks, 0));
            playAllButton.addClassName("sw-btn-primary");
            actions.add(playAllButton);
        }
        if (owner) {
            Button editButton = new Button("Редактировать", event -> openEditDialog());
            editButton.addClassName("sw-btn-ghost");
            Button addTrackButton = new Button("+ Добавить трек", event -> openAddTrackDialog());
            addTrackButton.addClassName("sw-btn-ghost");
            Button deleteButton = new Button("Удалить плейлист", event -> confirmDelete());
            deleteButton.addClassName("sw-btn-ghost");
            actions.add(editButton, addTrackButton, deleteButton);
        }
        content.add(actions);

        if (tracks.isEmpty()) {
            Span empty = new Span("В плейлисте пока нет треков.");
            empty.addClassName("sw-empty");
            empty.setWidthFull();
            content.add(empty);
            return;
        }

        content.add(new TrackTable(apiClient, auth, playerBar, tracks));

        if (owner) {
            content.add(buildOwnerTrackRemover(tracks));
        }
    }

    private void buildHeader() {
        HorizontalLayout header = new HorizontalLayout();
        header.addClassName("sw-detail-header");
        header.setWidthFull();

        String coverUrl = apiClient.resolveMediaUrl(playlist.coverUrl());
        if (coverUrl != null && !coverUrl.isBlank()) {
            Image cover = new Image(coverUrl, playlist.title());
            cover.addClassName("sw-detail-cover");
            header.add(cover);
        } else {
            Span placeholder = new Span("♫");
            placeholder.addClassName("sw-detail-cover-placeholder");
            placeholder.getStyle().set("background",
                    "linear-gradient(135deg, #24382b 0%, #1d2438 100%)");
            header.add(placeholder);
        }

        VerticalLayout info = new VerticalLayout();
        info.setPadding(false);
        info.setSpacing(false);

        String visibility = Boolean.TRUE.equals(playlist.isPublic()) ? "Публичный плейлист" : "Личный плейлист";
        Span kind = new Span(visibility);
        kind.addClassName("sw-detail-kind");
        H2 title = new H2(playlist.title());
        title.addClassName("sw-detail-title");
        title.getStyle().set("margin", "0");
        info.add(kind, title);

        String authorName = playlist.owner() != null
                ? (playlist.owner().displayName() != null ? playlist.owner().displayName()
                                                              : playlist.owner().username())
                : "—";
        Span author = new Span("Автор: " + authorName + " · треков: " + playlist.tracks().size());
        author.addClassName("sw-muted");
        info.add(author);

        if (playlist.description() != null && !playlist.description().isBlank()) {
            Span description = new Span(playlist.description());
            description.getStyle().set("max-width", "700px");
            info.add(description);
        }

        header.add(info);
        content.add(header);
    }

    private VerticalLayout buildOwnerTrackRemover(List<TrackDto> tracks) {
        VerticalLayout box = new VerticalLayout();
        box.addClassName("sw-card");
        box.setPadding(true);
        box.getStyle().set("margin-top", "16px");
        Span caption = new Span("Управление составом:");
        caption.getStyle().set("font-weight", "600");
        box.add(caption);
        for (TrackDto track : tracks) {
            HorizontalLayout row = new HorizontalLayout();
            row.addClassName("sw-track-row");
            row.setWidthFull();
            row.setAlignItems(Alignment.CENTER);

            Span name = new Span(track.title());
            name.getStyle().set("flex-grow", "1");
            row.add(name);

            Button removeButton = new Button("Убрать", event -> {
                try {
                    apiClient.removePlaylistTrack(playlistId, track.id());
                    Notification.show("Трек убран из плейлиста", 3000, Notification.Position.TOP_CENTER);
                    load();
                } catch (ApiCallException e) {
                    showError(e);
                }
            });
            removeButton.addClassName("sw-btn-ghost");
            row.add(removeButton);
            box.add(row);
        }
        return box;
    }

    private void openEditDialog() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Редактировать плейлист");

        TextField titleField = new TextField("Название");
        titleField.setValue(playlist.title());
        titleField.setMaxLength(200);
        TextArea descriptionField = new TextArea("Описание");
        descriptionField.setValue(playlist.description() == null ? "" : playlist.description());
        Checkbox publicCheckbox = new Checkbox("Публичный плейлист");
        publicCheckbox.setValue(Boolean.TRUE.equals(playlist.isPublic()));
        UploadField coverUpload = new UploadField("Новая обложка (необязательно)", IMAGE_TYPES);

        Button saveButton = new Button("Сохранить");
        saveButton.addClickListener(event -> {
            saveButton.setEnabled(false);
            try {
                String coverUrl = playlist.coverUrl();
                UploadField.SelectedFile selected = coverUpload.getSelected();
                if (selected != null) {
                    FileUploadDto uploaded = apiClient.uploadFile(selected.content(),
                            selected.filename(), selected.contentType());
                    coverUrl = uploaded.url();
                }
                apiClient.updatePlaylist(playlistId, new PlaylistRequest(
                        titleField.getValue().trim(),
                        descriptionField.getValue(),
                        publicCheckbox.getValue(),
                        coverUrl));
                dialog.close();
                Notification.show("Плейлист обновлён", 3000, Notification.Position.TOP_CENTER);
                load();
            } catch (ApiCallException e) {
                Notification.show(e.getMessage(), 4000, Notification.Position.TOP_CENTER);
            } finally {
                saveButton.setEnabled(true);
            }
        });
        Button cancelButton = new Button("Отмена", event -> dialog.close());

        VerticalLayout content = new VerticalLayout(titleField, descriptionField, publicCheckbox,
                coverUpload, new HorizontalLayout(saveButton, cancelButton));
        content.addClassName("sw-form");
        content.setWidth("400px");
        dialog.add(content);
        dialog.open();
    }

    private void openAddTrackDialog() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Добавить трек в плейлист");

        TextField searchField = new TextField("Поиск треков");
        searchField.setClearButtonVisible(true);
        VerticalLayout results = new VerticalLayout();
        results.setPadding(false);

        Runnable doSearch = () -> {
            results.removeAll();
            try {
                var page = apiClient.listTracks(searchField.getValue(), null, null, null, 0, 20, "title,asc");
                if (page.content().isEmpty()) {
                    results.add(new Span("Ничего не найдено."));
                }
                for (TrackDto track : page.content()) {
                    HorizontalLayout row = new HorizontalLayout();
                    row.addClassName("sw-track-row");
                    row.setWidthFull();
                    row.setAlignItems(Alignment.CENTER);
                    String artistName = track.artist() != null ? track.artist().name() : "";
                    Span name = new Span(track.title() + " — " + artistName);
                    name.getStyle().set("flex-grow", "1");
                    row.add(name);
                    Button addButton = new Button("Добавить", event -> {
                        try {
                            apiClient.addPlaylistTrack(playlistId, track.id());
                            Notification.show("Трек добавлен", 3000, Notification.Position.TOP_CENTER);
                            dialog.close();
                            load();
                        } catch (ApiCallException e) {
                            Notification.show(e.getMessage(), 4000, Notification.Position.TOP_CENTER);
                        }
                    });
                    addButton.addClassName("sw-btn-ghost");
                    row.add(addButton);
                    results.add(row);
                }
            } catch (ApiCallException e) {
                Notification.show(e.getMessage(), 4000, Notification.Position.TOP_CENTER);
            }
        };

        Button searchButton = new Button("Найти", event -> doSearch.run());
        searchButton.addClassName("sw-btn-primary");
        searchField.addKeyPressListener(com.vaadin.flow.component.Key.ENTER, event -> doSearch.run());

        VerticalLayout content = new VerticalLayout(searchField, searchButton, results);
        content.addClassName("sw-form");
        content.setWidth("520px");
        dialog.add(content);
        dialog.open();
        doSearch.run();
    }

    private void confirmDelete() {
        Nav.confirm("Удаление плейлиста",
                "Удалить плейлист «" + playlist.title() + "»? Действие необратимо.",
                "Удалить",
                () -> {
                    try {
                        apiClient.deletePlaylist(playlistId);
                        Notification.show("Плейлист удалён", 3000, Notification.Position.TOP_CENTER);
                        getUI().ifPresent(ui -> ui.navigate("playlists"));
                    } catch (ApiCallException e) {
                        showError(e);
                    }
                });
    }
}