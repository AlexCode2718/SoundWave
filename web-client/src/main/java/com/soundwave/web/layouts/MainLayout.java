package com.soundwave.web.layouts;

import com.soundwave.web.api.dto.ApiDtos.UserDto;
import com.soundwave.web.components.PlayerBar;
import com.soundwave.web.security.WebAuthService;
import com.soundwave.web.views.AdminView;
import com.soundwave.web.views.AlbumsView;
import com.soundwave.web.views.ArtistsView;
import com.soundwave.web.views.HistoryView;
import com.soundwave.web.views.HomeView;
import com.soundwave.web.views.LoginView;
import com.soundwave.web.views.PlaylistsView;
import com.soundwave.web.views.ProfileView;
import com.soundwave.web.views.TracksView;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.RouterLayout;
import com.vaadin.flow.router.RouterLink;

/** Основной макет: верхняя панель навигации + закреплённый снизу плеер. */
@StyleSheet("context://css/app.css")
public class MainLayout extends VerticalLayout implements RouterLayout {

    public MainLayout(WebAuthService authService, PlayerBar playerBar) {
        setPadding(false);
        setSpacing(false);
        setMargin(false);
        addClassName("sw-main-layout");

        addAttachListener(event -> getUI().ifPresent(ui ->
                ui.getElement().setAttribute("theme", "dark")));

        add(buildTopBar(authService));

        // Панель плеера закреплена снизу через position:fixed (см. CSS .sw-player),
        // поэтому её DOM-позиция не важна. Элемент <audio> плеера добавлен
        // в корень UI и при переходах между страницами не перемещается.
        add(playerBar);
    }

    private Component buildTopBar(WebAuthService authService) {
        HorizontalLayout bar = new HorizontalLayout();
        bar.addClassName("sw-topbar");
        bar.setWidthFull();
        bar.setAlignItems(Alignment.CENTER);
        bar.setSpacing(true);
        bar.setPadding(false);

        RouterLink logo = new RouterLink("", HomeView.class);
        logo.addClassName("sw-logo");
        Span mark = new Span("♪");
        mark.addClassName("sw-logo-mark");
        logo.add(mark, new Span("SoundWave"));
        bar.add(logo);

        bar.add(navLink("Треки", TracksView.class));
        bar.add(navLink("Альбомы", AlbumsView.class));
        bar.add(navLink("Исполнители", ArtistsView.class));
        bar.add(navLink("Плейлисты", PlaylistsView.class));
        bar.add(navLink("История", HistoryView.class));

        UserDto user = authService.getUser();
        HorizontalLayout userArea = new HorizontalLayout();
        userArea.addClassName("sw-topbar-user");
        userArea.setAlignItems(Alignment.CENTER);
        userArea.setSpacing(true);
        userArea.setPadding(false);

        if (user != null) {
            if ("ADMIN".equals(user.role())) {
                RouterLink adminLink = navLink("Админ", AdminView.class);
                userArea.add(adminLink);
                Span badge = new Span("ADMIN");
                badge.addClassName("sw-role-badge");
                userArea.add(badge);
            }
            String name = user.displayName() != null && !user.displayName().isBlank()
                    ? user.displayName()
                    : user.username();
            RouterLink profileLink = new RouterLink(name, ProfileView.class);
            profileLink.addClassName("sw-username");
            userArea.add(profileLink);
            userArea.add(new Button("Выйти", event -> {
                authService.logout();
                UI.getCurrent().navigate(LoginView.class);
            }));
        } else {
            userArea.add(navLink("Войти", LoginView.class));
        }
        bar.add(userArea);
        return bar;
    }

    private RouterLink navLink(String caption, Class<? extends Component> view) {
        RouterLink link = new RouterLink(caption, view);
        link.addClassName("sw-nav-link");
        return link;
    }
}