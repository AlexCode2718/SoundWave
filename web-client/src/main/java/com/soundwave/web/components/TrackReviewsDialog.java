package com.soundwave.web.components;

import com.soundwave.web.api.ApiClient;
import com.soundwave.web.api.ApiCallException;
import com.soundwave.web.api.dto.ApiDtos.ReviewDto;
import com.soundwave.web.api.dto.ApiDtos.ReviewRequest;
import com.soundwave.web.api.dto.ApiDtos.TrackDto;
import com.soundwave.web.api.dto.ApiDtos.UserDto;
import com.soundwave.web.security.WebAuthService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;

import java.util.List;

/** Диалог отзывов к треку: список + форма создания/редактирования. */
public class TrackReviewsDialog extends Dialog {

    private final ApiClient api;
    private final WebAuthService auth;
    private final TrackDto track;

    private final VerticalLayout reviewsList = new VerticalLayout();
    private final ComboBox<Integer> ratingSelect = new ComboBox<>();
    private final TextArea commentField = new TextArea();
    private final Button submitButton = new Button("Отправить отзыв");

    private Long myReviewId;

    public TrackReviewsDialog(ApiClient api, WebAuthService auth, TrackDto track) {
        this.api = api;
        this.auth = auth;
        this.track = track;

        setHeaderTitle("Отзывы: " + track.title());
        setModal(true);

        reviewsList.setPadding(false);
        reviewsList.setSpacing(false);

        ratingSelect.setItems(1, 2, 3, 4, 5);
        ratingSelect.setItemLabelGenerator(r -> r + " из 5");
        ratingSelect.setLabel("Оценка");
        commentField.setLabel("Комментарий");
        commentField.setMaxLength(2000);

        submitButton.addClickListener(event -> submit());

        VerticalLayout form = new VerticalLayout(ratingSelect, commentField, submitButton);
        form.setPadding(false);
        form.addClassName("sw-form");

        VerticalLayout content = new VerticalLayout();
        content.addClassName("sw-form");
        content.setWidth("520px");

        if (auth.isAuthenticated()) {
            content.add(reviewsList, form);
        } else {
            content.add(new Span("Войдите, чтобы оставлять отзывы."), reviewsList);
        }
        add(content);

        loadReviews();
    }

    private void loadReviews() {
        try {
            var page = api.listTrackReviews(track.id(), 0, 50);
            reviewsList.removeAll();
            UserDto me = auth.getUser();
            myReviewId = null;
            if (page.content().isEmpty()) {
                reviewsList.add(new Span("Отзывов пока нет."));
            }
            for (ReviewDto review : page.content()) {
                String author = review.author() != null
                        ? (review.author().displayName() != null ? review.author().displayName() : review.author().username())
                        : "Аноним";
                Span line = new Span(review.rating() + "★ — " + author + ": "
                        + (review.comment() != null && !review.comment().isBlank() ? review.comment() : "(без комментария)"));
                line.getStyle().set("padding", "4px 0");
                reviewsList.add(line);
                if (me != null && review.author() != null && me.id().equals(review.author().id())) {
                    myReviewId = review.id();
                    ratingSelect.setValue(review.rating());
                    if (review.comment() != null) {
                        commentField.setValue(review.comment());
                    }
                    submitButton.setText("Изменить мой отзыв");
                }
            }
        } catch (ApiCallException e) {
            Notification.show(e.getMessage(), 4000, Notification.Position.TOP_CENTER);
        }
    }

    private void submit() {
        if (ratingSelect.getValue() == null) {
            Notification.show("Выберите оценку", 3000, Notification.Position.TOP_CENTER);
            return;
        }
        try {
            if (myReviewId != null) {
                api.updateReview(myReviewId, new ReviewRequest(ratingSelect.getValue(), commentField.getValue()));
                Notification.show("Отзыв обновлён", 3000, Notification.Position.TOP_CENTER);
            } else {
                api.createReview(track.id(), new ReviewRequest(ratingSelect.getValue(), commentField.getValue()));
                Notification.show("Спасибо за отзыв!", 3000, Notification.Position.TOP_CENTER);
            }
            loadReviews();
        } catch (ApiCallException e) {
            Notification.show(e.getMessage(), 4000, Notification.Position.TOP_CENTER);
        }
    }
}
