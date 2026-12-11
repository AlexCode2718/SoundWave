package com.soundwave.web.views;

import com.soundwave.web.security.WebAuthService;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;

/** Базовый класс для страниц, требующих аутентификации. */
public abstract class ProtectedView extends PublicView implements BeforeEnterObserver {

    protected ProtectedView(WebAuthService auth, com.soundwave.web.components.PlayerBar playerBar) {
        super(auth, playerBar);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!auth.isAuthenticated()) {
            event.rerouteTo(LoginView.class);
            return;
        }
        loadData();
    }

    /** Загрузка данных страницы (вызывается после проверки аутентификации). */
    protected abstract void loadData();
}