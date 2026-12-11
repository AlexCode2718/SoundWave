package com.soundwave.web.views;

import com.soundwave.web.security.WebAuthService;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;

@Route("login")
@PageTitle("Вход — SoundWave")
@StyleSheet("context://css/app.css")
public class LoginView extends VerticalLayout {

    public LoginView(WebAuthService authService) {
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

        TextField loginField = new TextField("Логин или email");
        loginField.setMaxLength(255);
        PasswordField passwordField = new PasswordField("Пароль");
        passwordField.setMaxLength(72);

        Button loginButton = new Button("Войти", event ->
                doLogin(authService, loginField.getValue(), passwordField.getValue(), this));
        loginButton.addClassName("sw-btn-primary");
        loginButton.setWidthFull();
        loginField.addKeyPressListener(Key.ENTER, event ->
                doLogin(authService, loginField.getValue(), passwordField.getValue(), this));
        passwordField.addKeyPressListener(Key.ENTER, event ->
                doLogin(authService, loginField.getValue(), passwordField.getValue(), this));

        card.add(loginField, passwordField, loginButton);

        Span registerHint = new Span("Нет аккаунта? ");
        registerHint.addClassName("sw-auth-hint");
        registerHint.add(new RouterLink("Зарегистрируйтесь", RegisterView.class));
        card.add(registerHint);

        Button demoButton = new Button("Демо-доступ: user / user", event -> {
            loginField.setValue("user");
            passwordField.setValue("user");
        });
        demoButton.addClassName("sw-btn-ghost");
        demoButton.setWidthFull();
        card.add(demoButton);

        add(card);
    }

    private static void doLogin(WebAuthService authService, String login, String password,
                                com.vaadin.flow.component.Component view) {
        try {
            authService.login(login, password);
            view.getUI().ifPresent(ui -> ui.navigate(""));
        } catch (Exception e) {
            Notification.show("Неверный логин или пароль", 4000, Notification.Position.TOP_CENTER);
        }
    }
}