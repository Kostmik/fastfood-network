package com.example.fastfood_network.orders.model;

import static com.example.fastfood_network.shared.model.Rule.require;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Order {
    public enum Stage {
        DRAFT,
        QUEUED,
        COOKING,
        READY,
        COMPLETED,
        CANCELLED
    }

    public record Dish(String name, int price, String image) {
        public Dish(String name, int price) {
            this(name, price, null);
        }
    }

    public record Line(Dish dish, int quantity, boolean ready) {}

    public record Change(Stage stage, LocalDateTime time) {}

    private Stage stage = Stage.DRAFT;
    private Map<String, Line> lines = new LinkedHashMap<>();
    private List<Change> history = new ArrayList<>();

    private Order() {}

    public Order(LocalDateTime createdAt) {
        history.add(new Change(stage, createdAt));
    }

    public Stage getStage() {
        return stage;
    }

    public Map<String, Line> getLines() {
        return Collections.unmodifiableMap(lines);
    }

    public List<Change> getHistory() {
        return List.copyOf(history);
    }

    public long total() {
        return lines.values().stream()
                .mapToLong(line -> (long) line.dish.price * line.quantity)
                .sum();
    }

    public void edit(String code, Dish dish, int quantity) {
        require(stage == Stage.DRAFT, "Изменять можно только черновик");
        require(
                code != null && (dish != null || quantity == 0) && quantity >= 0 && quantity <= 99,
                "Выберите блюдо и количество до 99");
        if (quantity == 0) {
            lines.remove(code);
        } else {
            lines.put(code, new Line(dish, quantity, false));
        }
    }

    public void submit(LocalDateTime now) {
        require(stage == Stage.DRAFT, "Передать на кухню можно только черновик");
        require(!lines.isEmpty(), "Добавьте блюда в заказ");
        changeStage(Stage.QUEUED, now);
    }

    public void startCooking(LocalDateTime now) {
        require(stage == Stage.QUEUED, "Заказ должен находиться в очереди");
        changeStage(Stage.COOKING, now);
    }

    public void markReady(String code, LocalDateTime now) {
        Line line = lines.get(code);
        require(stage == Stage.COOKING && line != null, "Позиция не готовится");
        lines.put(code, new Line(line.dish, line.quantity, true));
        if (lines.values().stream().allMatch(Line::ready)) {
            changeStage(Stage.READY, now);
        }
    }

    public void complete(LocalDateTime now) {
        require(stage == Stage.READY, "Выдать можно только готовый заказ");
        changeStage(Stage.COMPLETED, now);
    }

    public void cancel(LocalDateTime now) {
        require(
                stage == Stage.DRAFT || stage == Stage.QUEUED,
                "Отмена возможна только до начала приготовления");
        changeStage(Stage.CANCELLED, now);
    }

    private void changeStage(Stage next, LocalDateTime now) {
        stage = next;
        history.add(new Change(next, now));
    }
}
