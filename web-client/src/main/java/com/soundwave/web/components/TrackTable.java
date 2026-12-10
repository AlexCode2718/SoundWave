package com.soundwave.web.components;

import com.soundwave.web.api.ApiClient;
import com.soundwave.web.api.dto.ApiDtos.TrackDto;
import com.soundwave.web.security.WebAuthService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.data.provider.ListDataProvider;

import java.util.List;

/** Переиспользуемая таблица треков с кнопками «Играть» и «Отзывы». */
public class TrackTable extends Grid<TrackDto> {

    public TrackTable(ApiClient api, WebAuthService auth, PlayerBar playerBar, List<TrackDto> tracks) {
        setSizeFull();

        setColumnReorderingAllowed(false);
        addClassName("sw-track-table");

        addComponentColumn(track -> {
            String coverUrl = track.album() != null
                    ? api.resolveMediaUrl(track.album().coverUrl())
                    : null;
            if (coverUrl != null && !coverUrl.isBlank()) {
                Image cover = new Image(coverUrl, track.title());
                cover.setWidth("44px");
                cover.setHeight("44px");
                cover.getStyle().set("border-radius", "6px");
                cover.getStyle().set("object-fit", "cover");
                // Инлайн-<img> садится на текстовую базовую линию ячейки, и в
                // хвосте line-box'а справа от обложки рисуется белый артефакт-«точка»;
                // блочный обложки не мешает (в flex-карточках проблемы нет)
                cover.getStyle().set("display", "block");
                return cover;
            }
            return new Span("♪");
        }).setHeader("").setWidth("56px").setFlexGrow(0);

        // Колонки упакованы влево фиксированными ширинами (без flex-grow):
        // свободное место остаётся справа, Genre стоит вплотную к Автору.
        addColumn(TrackDto::title).setHeader("Название").setWidth("190px").setFlexGrow(0);

        addColumn(track -> track.album() != null ? track.album().title() : "")
                .setHeader("Альбом").setWidth("160px").setFlexGrow(0);

        addColumn(track -> track.artist() != null ? track.artist().name() : "")
                .setHeader("Автор").setWidth("160px").setFlexGrow(0);

        addColumn(track -> Genres.ru(track.genre())).setHeader("Жанр")
                .setWidth("128px").setFlexGrow(0);

        addColumn(track -> Format.duration(track.durationSeconds()))
                .setHeader("Время").setWidth("72px").setFlexGrow(0);

        addColumn(track -> String.valueOf(track.playsCount() != null ? track.playsCount() : 0))
                .setHeader("Просл.").setWidth("72px").setFlexGrow(0);

        addComponentColumn(track -> {
            // Кнопка ставит в очередь весь отображаемый список треков,
            // начиная с нажатого — иначе «следующий/предыдущий» некуда листать
            Button playButton = new Button("▶ Играть",
                    event -> playerBar.playQueue(tracks, tracks.indexOf(track)));
            playButton.addClassName("sw-btn-ghost");
            playButton.getStyle().set("font-size", "14px");
            playButton.getStyle().set("padding", "6px 8px");
            playButton.setTooltipText("Играть: " + track.title());
            return playButton;
        }).setHeader("").setWidth("96px").setFlexGrow(0);

        addComponentColumn(track -> {
            long reviewsCount = track.reviewsCount() != null ? track.reviewsCount() : 0;
            Button reviewsButton = new Button("💬 " + reviewsCount,
                    event -> new TrackReviewsDialog(api, auth, track).open());
            reviewsButton.addClassName("sw-btn-ghost");
            reviewsButton.getStyle().set("font-size", "13px");
            reviewsButton.getStyle().set("padding", "6px 8px");
            reviewsButton.setTooltipText("Отзывы к треку «" + track.title() + "» (" + reviewsCount + ")");
            return reviewsButton;
        }).setHeader("").setWidth("80px").setFlexGrow(0);

        // Колонка-заглушка: впитывает весь свободный остаток ширины таблицы справа,
        // чтобы реальные колонки оставались упакованы влево фиксированными ширинами
        addColumn(track -> "").setHeader("").setWidth("0px").setFlexGrow(1);

        setDataProvider(new ListDataProvider<>(tracks));
    }
}