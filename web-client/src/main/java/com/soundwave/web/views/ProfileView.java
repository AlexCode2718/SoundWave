package com.soundwave.web.views;

import com.soundwave.web.api.ApiClient;
import com.soundwave.web.api.ApiCallException;
import com.soundwave.web.api.dto.ApiDtos.FileUploadDto;
import com.soundwave.web.api.dto.ApiDtos.UserDto;
import com.soundwave.web.components.Format;
import com.soundwave.web.components.PlayerBar;
import com.soundwave.web.components.UploadField;
import com.soundwave.web.layouts.MainLayout;
import com.soundwave.web.security.WebAuthService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;

/** Профиль пользователя: данные, редактирование, выход. */
@Route(value = "profile", layout = MainLayout.class)
@PageTitle("Профиль — SoundWave")
public class ProfileView extends ProtectedView {

    private static final String[] IMAGE_TYPES = {
            "image/png", "image/jpeg", "image/gif", "image/webp"
    };

    private final ApiClient apiClient;

    public ProfileView(WebAuthService auth, ApiClient api, PlayerBar playerBar) {
        super(auth, playerBar);
        this.apiClient = api;
    }

    @Override
    protected void loadData() {
        UserDto user = auth.getUser();
        if (user == null) {
            getUI().ifPresent(ui -> ui.navigate(LoginView.class));
            return;
        }

        H2 title = new H2("Профиль");
        title.addClassName("sw-page-title");
        add(title);

        VerticalLayout card = new VerticalLayout();
        card.addClassName("sw-card");
        card.addClassName("sw-form");
        card.setMaxWidth("560px");
        card.setWidthFull();

        String avatarUrl = apiClient.resolveMediaUrl(user.avatarUrl());
        HorizontalLayout avatarRow = new HorizontalLayout();
        avatarRow.setAlignItems(Alignment.CENTER);
        avatarRow.setSpacing(true);
        if (avatarUrl != null && !avatarUrl.isBlank()) {
            Image avatar = new Image(avatarUrl, "Аватар");
            avatar.setWidth("72px");
            avatar.setHeight("72px");
            avatar.getStyle().set("border-radius", "50%");
            avatar.getStyle().set("object-fit", "cover");
            avatarRow.add(avatar);
        } else {
            Span placeholder = new Span(user.username().isEmpty() ? "?"
                    : user.username().substring(0, 1).toUpperCase());
            placeholder.getStyle().set("width", "72px");
            placeholder.getStyle().set("height", "72px");
            placeholder.getStyle().set("border-radius", "50%");
            placeholder.getStyle().set("background", "#26262e");
            placeholder.getStyle().set("display", "flex");
            placeholder.getStyle().set("align-items", "center");
            placeholder.getStyle().set("justify-content", "center");
            placeholder.getStyle().set("font-size", "30px");
            placeholder.getStyle().set("font-weight", "700");
            placeholder.getStyle().set("color", "#a2a2ae");
            avatarRow.add(placeholder);
        }

        VerticalLayout avatarInfo = new VerticalLayout();
        avatarInfo.setPadding(false);
        avatarInfo.setSpacing(false);
        Span login = new Span("Логин: " + user.username());
        login.getStyle().set("font-weight", "700");
        Span email = new Span("Email: " + user.email());
        email.addClassName("sw-muted");
        Span role = new Span("Роль: " + user.role());
        role.addClassName("sw-muted");
        Span registered = new Span("Регистрация: " + Format.dateTime(user.createdAt()));
        registered.addClassName("sw-muted");
        avatarInfo.add(login, email, role, registered);
        avatarRow.add(avatarInfo);
        card.add(avatarRow);

        TextField displayNameField = new TextField("Отображаемое имя");
        displayNameField.setValue(user.displayName() == null ? "" : user.displayName());
        displayNameField.setMaxLength(100);
        UploadField avatarUpload = new UploadField("Новый аватар (необязательно)", IMAGE_TYPES);

        Button saveButton = new Button("Сохранить");
        saveButton.addClickListener(event -> {
            saveButton.setEnabled(false);
            try {
                String newAvatarUrl = user.avatarUrl();
                UploadField.SelectedFile selected = avatarUpload.getSelected();
                if (selected != null) {
                    FileUploadDto uploaded = apiClient.uploadFile(selected.content(),
                            selected.filename(), selected.contentType());
                    newAvatarUrl = uploaded.url();
                }
                auth.updateProfile(displayNameField.getValue(), newAvatarUrl);
                Notification.show("Профиль обновлён", 3000, Notification.Position.TOP_CENTER);
                getUI().ifPresent(ui -> ui.getPage().reload());
            } catch (ApiCallException e) {
                showError(e);
            } finally {
                saveButton.setEnabled(true);
            }
        });
        saveButton.addClassName("sw-btn-primary");

        card.add(displayNameField, avatarUpload, saveButton);
        add(card);

        Button logoutButton = new Button("Выйти", event -> {
            auth.logout();
            getUI().ifPresent(ui -> ui.navigate(LoginView.class));
        });
        logoutButton.addClassName("sw-btn-ghost");
        HorizontalLayout links = new HorizontalLayout(
                new RouterLink("Моя история прослушиваний", HistoryView.class),
                logoutButton);
        links.setAlignItems(Alignment.CENTER);
        links.getStyle().set("gap", "20px");
        links.getStyle().set("margin-top", "16px");
        add(links);
    }
}