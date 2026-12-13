package com.soundwave.web.views;

import com.soundwave.web.api.ApiClient;
import com.soundwave.web.api.ApiCallException;
import com.soundwave.web.api.dto.ApiDtos.FileUploadDto;
import com.soundwave.web.api.dto.ApiDtos.PageDto;
import com.soundwave.web.api.dto.ApiDtos.PlaylistDto;
import com.soundwave.web.api.dto.ApiDtos.PlaylistRequest;
import com.soundwave.web.components.Cards;
import com.soundwave.web.components.PlayerBar;
import com.soundwave.web.components.UploadField;
import com.soundwave.web.layouts.MainLayout;
import com.soundwave.web.security.WebAuthService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.util.List;

/** Плейлисты: свои + публичные, создание. */
@Route(value = "playlists", layout = MainLayout.class)
@PageTitle("Плейлисты — SoundWave")
public class PlaylistsView extends ProtectedView {

    private static final String[] IMAGE_TYPES = {
            "image/png", "image/jpeg", "image/gif", "image/webp"
    };

    private final ApiClient apiClient;

    private final VerticalLayout listArea = new VerticalLayout();
    private final TextField searchField = new TextField();

    public PlaylistsView(WebAuthService auth, ApiClient api, PlayerBar playerBar) {
        super(auth, playerBar);
        this.apiClient = api;

        H2 title = new H2("Плейлисты");
        title.addClassName("sw-page-title");
        add(title);

        Button createButton = new Button("+ Создать плейлист", event -> openCreateDialog());
        createButton.addClassName("sw-btn-primary");
        add(createButton);

        searchField.setPlaceholder("Поиск по названию…");
        searchField.setClearButtonVisible(true);
        Button searchButton = new Button("Найти", event -> load());
        searchButton.addClassName("sw-btn-ghost");
        searchField.addKeyPressListener(com.vaadin.flow.component.Key.ENTER, event -> load());
        HorizontalLayout searchRow = new HorizontalLayout(searchField, searchButton);
        searchRow.addClassName("sw-filter-bar");
        searchRow.setWidthFull();
        searchRow.setAlignItems(Alignment.BASELINE);
        add(searchRow);

        listArea.setWidthFull();
        listArea.setPadding(false);
        add(listArea);
    }

    @Override
    protected void loadData() {
        load();
    }

    private void load() {
        listArea.removeAll();
        try {
            PageDto<PlaylistDto> page = apiClient.listPlaylists(null, searchField.getValue(), 0, 50);
            List<PlaylistDto> playlists = page.content();
            if (playlists.isEmpty()) {
                Span empty = new Span("Плейлистов пока нет. Создайте первый!");
                empty.addClassName("sw-empty");
                empty.setWidthFull();
                listArea.add(empty);
                return;
            }
            HorizontalLayout grid = new HorizontalLayout();
            grid.addClassName("sw-card-grid");
            for (PlaylistDto playlist : playlists) {
                grid.add(Cards.playlistCard(apiClient, playlist));
            }
            listArea.add(grid);
        } catch (ApiCallException e) {
            showError(e);
        }
    }

    private void openCreateDialog() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Новый плейлист");

        TextField titleField = new TextField("Название");
        titleField.setMaxLength(200);
        TextArea descriptionField = new TextArea("Описание");
        descriptionField.setMaxLength(2000);
        Checkbox publicCheckbox = new Checkbox("Публичный плейлист");
        UploadField coverUpload = new UploadField("Обложка (необязательно)", IMAGE_TYPES);

        Button saveButton = new Button("Создать");
        saveButton.addClickListener(event -> {
            if (titleField.getValue() == null || titleField.getValue().isBlank()) {
                Notification.show("Введите название", 3000, Notification.Position.TOP_CENTER);
                return;
            }
            saveButton.setEnabled(false);
            try {
                String coverUrl = uploadCover(coverUpload);
                PlaylistDto created = apiClient.createPlaylist(new PlaylistRequest(
                        titleField.getValue().trim(),
                        descriptionField.getValue(),
                        publicCheckbox.getValue(),
                        coverUrl));
                dialog.close();
                Notification.show("Плейлист создан", 3000, Notification.Position.TOP_CENTER);
                getUI().ifPresent(ui -> ui.navigate("playlists/" + created.id()));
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

    /** Загружает выбранный файл на backend; возвращает URL или null. */
    private String uploadCover(UploadField uploadField) {
        UploadField.SelectedFile selected = uploadField.getSelected();
        if (selected == null) {
            return null;
        }
        FileUploadDto uploaded = apiClient.uploadFile(selected.content(),
                selected.filename(), selected.contentType());
        return uploaded.url();
    }
}