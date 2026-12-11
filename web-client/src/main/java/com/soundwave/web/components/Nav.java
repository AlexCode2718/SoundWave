package com.soundwave.web.components;

import com.vaadin.flow.component.button.Button;

/** Хелперы навигации и диалогов. */
public final class Nav {

    private Nav() {
    }

    /** Кнопка-ссылка на произвольный маршрут (например, с параметром: albums/42). */
    public static Button link(String text, String route) {
        Button button = new Button(text);
        button.addClassName("sw-btn-link");
        button.addClickListener(event -> button.getUI().ifPresent(ui -> ui.navigate(route)));
        return button;
    }

    /** Модальное диалоговое окно подтверждения. */
    public static void confirm(String header, String text, String confirmText, Runnable action) {
        com.vaadin.flow.component.dialog.Dialog dialog = new com.vaadin.flow.component.dialog.Dialog();
        dialog.setHeaderTitle(header);
        com.vaadin.flow.component.button.Button confirmButton = new com.vaadin.flow.component.button.Button(
                confirmText, event -> {
                    dialog.close();
                    action.run();
                });
        confirmButton.getElement().getThemeList().add("error");
        com.vaadin.flow.component.button.Button cancelButton = new com.vaadin.flow.component.button.Button(
                "Отмена", event -> dialog.close());
        dialog.add(new com.vaadin.flow.component.html.Span(text),
                new com.vaadin.flow.component.orderedlayout.HorizontalLayout(cancelButton, confirmButton));
        dialog.open();
    }
}