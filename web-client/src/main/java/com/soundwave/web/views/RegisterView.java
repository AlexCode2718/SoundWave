package com.soundwave.web.views;

import com.soundwave.web.security.WebAuthService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;

@Route("register")
@PageTitle("Регистрация — SoundWave")
@StyleSheet("context://css/app.css")
public class RegisterView extends VerticalLayout {

    public RegisterView(WebAuthService authService) {
        addClassName("sw-auth-page");
        setSizeFull();

        VerticalLayout card = new VerticalLayout();
        card.addClassName("sw-auth-card");
        card.addClassName("sw-form");
        card.setWidth("380px");
        card.setPadding(false);
        card.setSpacing(false);

        Span logo = new Span("♪ SoundWave");
        logo.addClassName("sw-auth-logo");
        card.add(logo);

        TextField username = new TextField("Имя пользователя");
        username.setMaxLength(50);
        EmailField email = new EmailField("Email");
        PasswordField password = new PasswordField("Пароль");
        password.setMinLength(4);
        password.setMaxLength(72);
        TextField displayName = new TextField("Отображаемое имя (необязательно)");
        displayName.setMaxLength(100);

        Button registerButton = new Button("Зарегистрироваться", event -> {
            String usernameError = validateUsername(username.getValue());
            if (usernameError != null) {
                showError(usernameError);
                return;
            }
            try {
                authService.register(username.getValue().trim(), email.getValue().trim(),
                        password.getValue(), displayName.getValue().trim());
                getUI().ifPresent(ui -> ui.navigate(""));
            } catch (Exception e) {
                showError(e);
            }
        });
        registerButton.addClassName("sw-btn-primary");
        registerButton.setWidthFull();

        card.add(username, email, password, displayName, registerButton);

        Span loginHint = new Span("Уже есть аккаунт? ");
        loginHint.addClassName("sw-auth-hint");
        loginHint.add(new RouterLink("Войдите", LoginView.class));
        card.add(loginHint);

        add(card);
    }

    private void showError(String message) {
        Notification.show(message, 4000, Notification.Position.TOP_CENTER);
    }

    private void showError(Exception e) {
        showError(e.getMessage() != null ? e.getMessage() : "Ошибка регистрации");
    }

    private String validateUsername(String value) {
        if (value == null || value.trim().length() < 3 || value.trim().length() > 50) {
            return "Имя пользователя: от 3 до 50 символов";
        }
        if (!value.trim().matches("^[a-zA-Z0-9_]+$")) {
            return "Имя пользователя: только латиница, цифры и подчёркивание";
        }
        return null;
    }
}