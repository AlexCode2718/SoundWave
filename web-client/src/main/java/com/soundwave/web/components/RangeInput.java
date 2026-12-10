package com.soundwave.web.components;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasSize;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.shared.Registration;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Нативный HTML-слайдер ({@code <input type="range">}).
 * Значение отправляется на сервер после завершения перетаскивания
 * (событие {@code change}), чтобы не заспамить RPC-трафик во время драга.
 */
@Tag("input")
public class RangeInput extends Component implements HasSize {

    private final double min;
    private final double max;
    private final List<Consumer<Double>> listeners = new ArrayList<>();
    private double value;

    public RangeInput(double min, double max, double step) {
        this.min = min;
        this.max = max;
        this.value = min;
        getElement().setAttribute("type", "range");
        getElement().setAttribute("min", String.valueOf(min));
        getElement().setAttribute("max", String.valueOf(max));
        getElement().setAttribute("step", String.valueOf(step));
        getElement().addEventListener("change", event -> {
            elemental.json.JsonValue raw = event.getEventData().get("element.value");
            if (raw == null) {
                return;
            }
            double parsed;
            try {
                // значение приходит либо числом, либо строкой — asString()
                // корректно представляет оба случая
                parsed = Double.parseDouble(raw.asString());
            } catch (NumberFormatException e) {
                return;
            }
            value = clamp(parsed);
            for (Consumer<Double> listener : List.copyOf(listeners)) {
                listener.accept(value);
            }
        }).addEventData("element.value");
        setPresentationValue();
    }

    public double getValue() {
        return value;
    }

    /** Установить значение без события (программно, например из тика плеера). */
    public void setValue(double newValue) {
        value = clamp(newValue);
        setPresentationValue();
    }

    public Registration addValueChangeListener(Consumer<Double> listener) {
        listeners.add(listener);
        return () -> listeners.remove(listener);
    }

    private double clamp(double candidate) {
        return Math.min(max, Math.max(min, candidate));
    }

    private void setPresentationValue() {
        getElement().setProperty("value", value);
    }
}