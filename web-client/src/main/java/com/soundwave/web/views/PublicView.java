package com.soundwave.web.views;

import com.soundwave.web.api.ApiCallException;
import com.soundwave.web.api.dto.ApiDtos.TrackDto;
import com.soundwave.web.components.PlayerBar;
import com.soundwave.web.security.WebAuthService;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterListener;

/** Базовый класс для публичных страниц (каталог доступен без входа). */
public abstract class PublicView extends VerticalLayout {

    protected final WebAuthService auth;
    protected final PlayerBar playerBar;

    protected PublicView(WebAuthService auth, PlayerBar playerBar) {
        this.auth = auth;
        this.playerBar = playerBar;
        initStyles();
    }

    protected void initStyles() {
        setWidthFull();
        setPadding(false);
        setSpacing(false);
        addClassName("sw-view");
    }

    protected void showError(String message) {
        Notification.show(message, 4000, Notification.Position.TOP_CENTER);
    }

    protected void showError(ApiCallException e) {
        showError(e.getMessage());
    }

    protected void playTrack(TrackDto track) {
        playerBar.playTrack(track);
    }
}