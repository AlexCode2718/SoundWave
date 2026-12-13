package com.soundwave.web.views;

import com.soundwave.web.api.ApiClient;
import com.soundwave.web.api.ApiCallException;
import com.soundwave.web.api.dto.ApiDtos.AlbumDto;
import com.soundwave.web.api.dto.ApiDtos.AlbumRequest;
import com.soundwave.web.api.dto.ApiDtos.ArtistDto;
import com.soundwave.web.api.dto.ApiDtos.ArtistRequest;
import com.soundwave.web.api.dto.ApiDtos.FileUploadDto;
import com.soundwave.web.api.dto.ApiDtos.TrackDto;
import com.soundwave.web.api.dto.ApiDtos.TrackRequest;
import com.soundwave.web.api.dto.ApiDtos.UserDto;
import com.soundwave.web.components.Format;
import com.soundwave.web.components.Genres;
import com.soundwave.web.components.Nav;
import com.soundwave.web.components.PlayerBar;
import com.soundwave.web.components.UploadField;
import com.soundwave.web.layouts.MainLayout;
import com.soundwave.web.security.WebAuthService;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.util.List;

/** Админ-панель: управление каталогом и пользователями. */
@Route(value = "admin", layout = MainLayout.class)
@PageTitle("Админ — SoundWave")
public class AdminView extends ProtectedView {

    private static final String[] IMAGE_TYPES = {
            "image/png", "image/jpeg", "image/gif", "image/webp"
    };
    private static final String[] AUDIO_TYPES = {
            "audio/mpeg", "audio/mp3", "audio/wav", "audio/x-wav", "audio/ogg",
            "audio/flac", "audio/aac", "audio/mp4", "audio/x-m4a", "audio/webm"
    };

    private final ApiClient apiClient;

    private Grid<ArtistDto> artistsGrid;
    private Grid<AlbumDto> albumsGrid;
    private Grid<TrackDto> tracksGrid;
    private Grid<UserDto> usersGrid;

    public AdminView(WebAuthService auth, ApiClient api, PlayerBar playerBar) {
        super(auth, playerBar);
        this.apiClient = api;
    }

    @Override
    public void beforeEnter(com.vaadin.flow.router.BeforeEnterEvent event) {
        if (!auth.isAuthenticated()) {
            event.rerouteTo(LoginView.class);
            return;
        }
        if (!auth.isAdmin()) {
            Notification.show("Раздел доступен только администраторам", 4000,
                    Notification.Position.TOP_CENTER);
            event.rerouteTo(HomeView.class);
            return;
        }
        buildUi();
    }

    @Override
    protected void loadData() {
        // всё выполняется в beforeEnter
    }

    private void buildUi() {
        removeAll();
        H2 title = new H2("Админ-панель");
        title.addClassName("sw-page-title");
        add(title);

        TabSheet tabSheet = new TabSheet();
        tabSheet.setSizeFull();
        tabSheet.add("Исполнители", buildArtistsTab());
        tabSheet.add("Альбомы", buildAlbumsTab());
        tabSheet.add("Треки", buildTracksTab());
        tabSheet.add("Пользователи", buildUsersTab());
        add(tabSheet);
    }

    // --- Исполнители ---

    private VerticalLayout buildArtistsTab() {
        VerticalLayout tab = new VerticalLayout();
        Button createButton = new Button("+ Создать исполнителя", event -> openArtistDialog(null));
        createButton.addClassName("sw-btn-primary");
        artistsGrid = new Grid<>();
        artistsGrid.addClassName("sw-admin-grid");
        artistsGrid.addColumn(ArtistDto::name).setHeader("Имя").setFlexGrow(1);
        artistsGrid.addColumn(a -> a.country() == null ? "" : a.country()).setHeader("Страна");
        artistsGrid.addComponentColumn(artist -> {
            Button editButton = new Button("Изменить", event -> openArtistDialog(artist));
            editButton.addClassName("sw-btn-ghost");
            Button deleteButton = new Button("Удалить", event -> confirmDeleteArtist(artist));
            deleteButton.addClassName("sw-btn-ghost");
            return new HorizontalLayout(editButton, deleteButton);
        }).setHeader("Действия");
        tab.add(createButton, artistsGrid);
        refreshArtists();
        return tab;
    }

    private void refreshArtists() {
        try {
            artistsGrid.setItems(apiClient.listArtists(null, 0, 100, "name,asc").content());
        } catch (ApiCallException e) {
            showError(e);
        }
    }

    private void openArtistDialog(ArtistDto artist) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(artist == null ? "Новый исполнитель" : "Исполнитель: " + artist.name());

        TextField nameField = new TextField("Имя");
        nameField.setMaxLength(200);
        TextField countryField = new TextField("Страна");
        countryField.setMaxLength(100);
        TextArea biographyField = new TextArea("Биография");
        UploadField avatarUpload = new UploadField("Аватар (файл или URL)", IMAGE_TYPES);
        TextField avatarField = new TextField("URL аватара");
        avatarField.setMaxLength(500);

        if (artist != null) {
            nameField.setValue(artist.name());
            countryField.setValue(artist.country() == null ? "" : artist.country());
            biographyField.setValue(artist.biography() == null ? "" : artist.biography());
            avatarField.setValue(artist.avatarUrl() == null ? "" : artist.avatarUrl());
        }

        Button saveButton = new Button("Сохранить");
        saveButton.addClickListener(event -> {
            saveButton.setEnabled(false);
            try {
                String avatarUrl = resolveUploadOrUrl(avatarUpload, avatarField.getValue());
                ArtistRequest request = new ArtistRequest(nameField.getValue().trim(),
                        biographyField.getValue(), countryField.getValue(), avatarUrl);
                if (artist == null) {
                    apiClient.createArtist(request);
                } else {
                    apiClient.updateArtist(artist.id(), request);
                }
                dialog.close();
                Notification.show("Сохранено", 3000, Notification.Position.TOP_CENTER);
                refreshArtists();
            } catch (ApiCallException e) {
                Notification.show(e.getMessage(), 4000, Notification.Position.TOP_CENTER);
            } finally {
                saveButton.setEnabled(true);
            }
        });
        Button cancelButton = new Button("Отмена", event -> dialog.close());
        VerticalLayout content = new VerticalLayout(nameField, countryField, biographyField,
                avatarUpload, avatarField, new HorizontalLayout(saveButton, cancelButton));
        content.addClassName("sw-form");
        content.setWidth("420px");
        dialog.add(content);
        dialog.open();
    }

    private void confirmDeleteArtist(ArtistDto artist) {
        Nav.confirm("Удаление исполнителя",
                "Удалить «" + artist.name() + "» вместе со всеми альбомами и треками?",
                "Удалить",
                () -> {
                    try {
                        apiClient.deleteArtist(artist.id());
                        Notification.show("Исполнитель удалён", 3000, Notification.Position.TOP_CENTER);
                        refreshArtists();
                    } catch (ApiCallException e) {
                        showError(e);
                    }
                });
    }

    // --- Альбомы ---

    private VerticalLayout buildAlbumsTab() {
        VerticalLayout tab = new VerticalLayout();
        Button createButton = new Button("+ Создать альбом", event -> openAlbumDialog(null));
        createButton.addClassName("sw-btn-primary");
        albumsGrid = new Grid<>();
        albumsGrid.addClassName("sw-admin-grid");
        albumsGrid.addColumn(AlbumDto::title).setHeader("Название").setFlexGrow(1);
        albumsGrid.addColumn(a -> a.artist() != null ? a.artist().name() : "").setHeader("Исполнитель");
        albumsGrid.addColumn(a -> a.releaseDate() == null ? "" : a.releaseDate().toString())
                .setHeader("Дата выхода");
        albumsGrid.addComponentColumn(album -> {
            Button editButton = new Button("Изменить", event -> openAlbumDialog(album));
            editButton.addClassName("sw-btn-ghost");
            Button deleteButton = new Button("Удалить", event -> confirmDeleteAlbum(album));
            deleteButton.addClassName("sw-btn-ghost");
            return new HorizontalLayout(editButton, deleteButton);
        }).setHeader("Действия");
        tab.add(createButton, albumsGrid);
        refreshAlbums();
        return tab;
    }

    private void refreshAlbums() {
        try {
            albumsGrid.setItems(apiClient.listAlbums(null, null, 0, 100, null).content());
        } catch (ApiCallException e) {
            showError(e);
        }
    }

    private void openAlbumDialog(AlbumDto album) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(album == null ? "Новый альбом" : "Альбом: " + album.title());

        TextField titleField = new TextField("Название");
        titleField.setMaxLength(200);
        ComboBox<ArtistDto> artistSelect = new ComboBox<>("Исполнитель");
        artistSelect.setItems(fetchArtistsQuietly());
        artistSelect.setItemLabelGenerator(ArtistDto::name);
        DatePicker releaseDate = new DatePicker("Дата выхода");
        UploadField coverUpload = new UploadField("Обложка (файл или URL)", IMAGE_TYPES);
        TextField coverField = new TextField("URL обложки");
        coverField.setMaxLength(500);

        if (album != null) {
            titleField.setValue(album.title());
            fetchArtistsQuietly().stream()
                    .filter(a -> album.artist() != null && a.id().equals(album.artist().id()))
                    .findFirst().ifPresent(artistSelect::setValue);
            releaseDate.setValue(album.releaseDate());
            coverField.setValue(album.coverUrl() == null ? "" : album.coverUrl());
        }

        Button saveButton = new Button("Сохранить");
        saveButton.addClickListener(event -> {
            if (artistSelect.getValue() == null) {
                Notification.show("Выберите исполнителя", 3000, Notification.Position.TOP_CENTER);
                return;
            }
            saveButton.setEnabled(false);
            try {
                String coverUrl = resolveUploadOrUrl(coverUpload, coverField.getValue());
                AlbumRequest request = new AlbumRequest(titleField.getValue().trim(),
                        artistSelect.getValue().id(), releaseDate.getValue(), coverUrl);
                if (album == null) {
                    apiClient.createAlbum(request);
                } else {
                    apiClient.updateAlbum(album.id(), request);
                }
                dialog.close();
                Notification.show("Сохранено", 3000, Notification.Position.TOP_CENTER);
                refreshAlbums();
            } catch (ApiCallException e) {
                Notification.show(e.getMessage(), 4000, Notification.Position.TOP_CENTER);
            } finally {
                saveButton.setEnabled(true);
            }
        });
        Button cancelButton = new Button("Отмена", event -> dialog.close());
        VerticalLayout content = new VerticalLayout(titleField, artistSelect, releaseDate,
                coverUpload, coverField, new HorizontalLayout(saveButton, cancelButton));
        content.addClassName("sw-form");
        content.setWidth("420px");
        dialog.add(content);
        dialog.open();
    }

    private List<ArtistDto> fetchArtistsQuietly() {
        try {
            return apiClient.listArtists(null, 0, 100, "name,asc").content();
        } catch (ApiCallException e) {
            return List.of();
        }
    }

    private void confirmDeleteAlbum(AlbumDto album) {
        Nav.confirm("Удаление альбома",
                "Удалить альбом «" + album.title() + "» вместе со всеми треками?",
                "Удалить",
                () -> {
                    try {
                        apiClient.deleteAlbum(album.id());
                        Notification.show("Альбом удалён", 3000, Notification.Position.TOP_CENTER);
                        refreshAlbums();
                        refreshTracks();
                    } catch (ApiCallException e) {
                        showError(e);
                    }
                });
    }

    // --- Треки ---

    private VerticalLayout buildTracksTab() {
        VerticalLayout tab = new VerticalLayout();
        Button createButton = new Button("+ Создать трек", event -> openTrackDialog(null));
        createButton.addClassName("sw-btn-primary");
        tracksGrid = new Grid<>();
        tracksGrid.addClassName("sw-admin-grid");
        tracksGrid.addColumn(TrackDto::title).setHeader("Название").setFlexGrow(1);
        tracksGrid.addColumn(t -> t.album() != null ? t.album().title() : "").setHeader("Альбом");
        tracksGrid.addColumn(t -> Genres.ru(t.genre())).setHeader("Жанр");
        tracksGrid.addColumn(t -> String.valueOf(t.playsCount())).setHeader("Прослушиваний");
        tracksGrid.addComponentColumn(track -> {
            Button editButton = new Button("Изменить", event -> openTrackDialog(track));
            editButton.addClassName("sw-btn-ghost");
            Button deleteButton = new Button("Удалить", event -> confirmDeleteTrack(track));
            deleteButton.addClassName("sw-btn-ghost");
            return new HorizontalLayout(editButton, deleteButton);
        }).setHeader("Действия");
        tab.add(createButton, tracksGrid);
        refreshTracks();
        return tab;
    }

    private void refreshTracks() {
        try {
            tracksGrid.setItems(apiClient.listTracks(null, null, null, null, 0, 100, "title,asc").content());
        } catch (ApiCallException e) {
            showError(e);
        }
    }

    private void openTrackDialog(TrackDto track) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(track == null ? "Новый трек" : "Трек: " + track.title());

        TextField titleField = new TextField("Название");
        titleField.setMaxLength(200);
        ComboBox<AlbumDto> albumSelect = new ComboBox<>("Альбом");
        albumSelect.setItems(fetchAlbumsQuietly());
        albumSelect.setItemLabelGenerator(AlbumDto::title);
        ComboBox<String> genreSelect = new ComboBox<>("Жанр");
        genreSelect.setItems("POP", "ROCK", "HIP_HOP", "ELECTRONIC", "JAZZ", "CLASSICAL", "EDM", "FOLK", "OTHER");
        genreSelect.setItemLabelGenerator(Genres::ru);
        Span durationHint = new Span();
        durationHint.addClassName("sw-upload-status");
        UploadField audioUpload = new UploadField("Аудиофайл (или URL ниже)", AUDIO_TYPES);
        TextField audioField = new TextField("URL аудиофайла");
        audioField.setMaxLength(500);

        // Длительность и номер трека вручную не вводятся: длительность определяется
        // автоматически по аудио (MP3 — подсчётом кадров, остальные форматы —
        // метаданные), номер трека при редактировании сохраняется из прежней версии
        int[] durationBox = {track != null && track.durationSeconds() != null
                ? track.durationSeconds() : 0};
        Integer trackNumber = track != null ? track.trackNumber() : null;
        audioUpload.setAudioDurationListener(seconds -> {
            if (seconds != null && seconds > 0) {
                durationBox[0] = (int) Math.round(seconds);
                durationHint.setText("Длительность определена автоматически: "
                        + Format.duration(durationBox[0]));
            } else {
                durationHint.setText("Не удалось определить длительность аудио");
            }
        });
        if (track != null && durationBox[0] > 0) {
            durationHint.setText("Текущая длительность: " + Format.duration(durationBox[0])
                    + " (обновится после смены аудио)");
        }
        Runnable probeAudioUrl = () -> {
            // если выбран файл — аудио берётся из него, и URL не опрашиваем:
            // иначе длительность от URL не соответствует выбранному файлу
            if (audioUpload.getSelected() != null) {
                return;
            }
            String value = audioField.getValue() == null ? "" : audioField.getValue().trim();
            if (!value.isBlank()) {
                audioUpload.probeUrl(apiClient.resolveMediaUrl(value));
            }
        };
        audioField.addBlurListener(event -> probeAudioUrl.run());
        audioField.addKeyPressListener(Key.ENTER, event -> probeAudioUrl.run());
        UploadField coverUpload = new UploadField("Обложка трека (файл или URL)", IMAGE_TYPES);
        TextField coverField = new TextField("URL обложки");
        coverField.setMaxLength(500);

        if (track != null) {
            titleField.setValue(track.title());
            fetchAlbumsQuietly().stream()
                    .filter(a -> track.album() != null && a.id().equals(track.album().id()))
                    .findFirst().ifPresent(albumSelect::setValue);
            genreSelect.setValue(track.genre());
            audioField.setValue(track.audioUrl());
            coverField.setValue(track.coverUrl() == null ? "" : track.coverUrl());
        }

        Button saveButton = new Button("Сохранить");
        saveButton.addClickListener(event -> {
            if (albumSelect.getValue() == null) {
                Notification.show("Выберите альбом",
                        3000, Notification.Position.TOP_CENTER);
                return;
            }
            saveButton.setEnabled(false);
            try {
                String audioUrl = resolveUploadOrUrl(audioUpload, audioField.getValue());
                String coverUrl = resolveUploadOrUrl(coverUpload, coverField.getValue());
                if (audioUrl == null || audioUrl.isBlank()) {
                    Notification.show("Укажите аудиофайл или URL аудио",
                            3000, Notification.Position.TOP_CENTER);
                    return;
                }
                // Длительность не обязательна: если автоматически определить её
                // не удалось, сохраняем NULL (в таблицах будет пусто)
                TrackRequest request = new TrackRequest(titleField.getValue().trim(),
                        albumSelect.getValue().id(), trackNumber,
                        genreSelect.getValue(),
                        durationBox[0] > 0 ? durationBox[0] : null, audioUrl.trim(),
                        coverUrl == null || coverUrl.isBlank() ? null : coverUrl.trim());
                if (track == null) {
                    apiClient.createTrack(request);
                } else {
                    apiClient.updateTrack(track.id(), request);
                }
                dialog.close();
                Notification.show("Сохранено", 3000, Notification.Position.TOP_CENTER);
                refreshTracks();
            } catch (ApiCallException e) {
                Notification.show(e.getMessage(), 4000, Notification.Position.TOP_CENTER);
            } finally {
                saveButton.setEnabled(true);
            }
        });
        Button cancelButton = new Button("Отмена", event -> dialog.close());
        VerticalLayout content = new VerticalLayout(titleField, albumSelect,
                genreSelect, durationHint, audioUpload, audioField, coverUpload,
                coverField, new HorizontalLayout(saveButton, cancelButton));
        content.addClassName("sw-form");
        content.setWidth("460px");
        dialog.add(content);
        dialog.open();
    }

    /**
     * Если выбран файл — загружает его на backend и возвращает полученный URL;
     * иначе возвращает переданный URL (может быть null/пустым).
     */
    private String resolveUploadOrUrl(UploadField uploadField, String urlValue) {
        UploadField.SelectedFile selected = uploadField.getSelected();
        if (selected != null) {
            FileUploadDto uploaded = apiClient.uploadFile(selected.content(),
                    selected.filename(), selected.contentType());
            return uploaded.url();
        }
        return urlValue;
    }

    private List<AlbumDto> fetchAlbumsQuietly() {
        try {
            return apiClient.listAlbums(null, null, 0, 100, null).content();
        } catch (ApiCallException e) {
            return List.of();
        }
    }

    private void confirmDeleteTrack(TrackDto track) {
        Nav.confirm("Удаление трека",
                "Удалить трек «" + track.title() + "»?",
                "Удалить",
                () -> {
                    try {
                        apiClient.deleteTrack(track.id());
                        Notification.show("Трек удалён", 3000, Notification.Position.TOP_CENTER);
                        refreshTracks();
                    } catch (ApiCallException e) {
                        showError(e);
                    }
                });
    }

    // --- Пользователи ---

    private VerticalLayout buildUsersTab() {
        VerticalLayout tab = new VerticalLayout();
        usersGrid = new Grid<>();
        usersGrid.addClassName("sw-admin-grid");
        usersGrid.addColumn(UserDto::username).setHeader("Логин");
        usersGrid.addColumn(UserDto::email).setHeader("Email").setFlexGrow(1);
        usersGrid.addColumn(u -> u.displayName() == null ? "" : u.displayName()).setHeader("Имя");
        usersGrid.addColumn(UserDto::role).setHeader("Роль");
        usersGrid.addComponentColumn(user -> {
            String newRole = "ADMIN".equals(user.role()) ? "USER" : "ADMIN";
            Button roleButton = new Button("Сделать " + newRole, event -> {
                try {
                    apiClient.changeRole(user.id(), newRole);
                    Notification.show("Роль изменена", 3000, Notification.Position.TOP_CENTER);
                    refreshUsers();
                } catch (ApiCallException e) {
                    showError(e);
                }
            });
            roleButton.addClassName("sw-btn-ghost");
            return roleButton;
        }).setHeader("Действия");
        tab.add(usersGrid);
        refreshUsers();
        return tab;
    }

    private void refreshUsers() {
        try {
            usersGrid.setItems(apiClient.listUsers(0, 100).content());
        } catch (ApiCallException e) {
            showError(e);
        }
    }
}