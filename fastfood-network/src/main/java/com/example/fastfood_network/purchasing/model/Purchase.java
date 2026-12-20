package com.example.fastfood_network.purchasing.model;

import static com.example.fastfood_network.shared.model.Rule.require;

import com.example.fastfood_network.shared.model.Rule;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Purchase {
    public record Item(String product, BigDecimal kg, LocalDate expiry) {}

    private String supplier;
    private List<Item> items = new ArrayList<>();

    public enum Stage {
        DRAFT,
        SENT,
        CONFIRMED,
        REFUSED,
        SHIPPED,
        ARRIVED,
        PASSED,
        FAILED,
        ACCEPTED,
        RETURNED
    }

    private Stage stage = Stage.DRAFT;

    private Purchase() {}

    public Purchase(String supplier) {
        this.supplier = supplier;
    }

    public String getSupplier() {
        return supplier;
    }

    public Stage getStage() {
        return stage;
    }

    public List<Item> getItems() {
        return List.copyOf(items);
    }

    public boolean needsProduct(String name) {
        return switch (stage) {
            case REFUSED, RETURNED, ACCEPTED, FAILED -> false;
            default -> items.stream().anyMatch(item -> item.product().equals(name));
        };
    }

    public void add(Item item, LocalDate today) {
        require(stage == Stage.DRAFT, "Закупка уже отправлена");
        Rule.quantity(item.kg, false);
        require(item.expiry != null && !item.expiry.isBefore(today), "Проверьте срок годности");
        items.add(item);
    }

    public void advance(Stage target, LocalDate today) {
        if (stage == Stage.DRAFT && target == Stage.SENT) {
            require(!items.isEmpty(), "Добавьте продукты в закупку");
        }
        boolean allowed =
                switch (stage) {
                    case DRAFT -> target == Stage.SENT;
                    case SENT -> target == Stage.CONFIRMED || target == Stage.REFUSED;
                    case CONFIRMED -> target == Stage.SHIPPED || target == Stage.REFUSED;
                    case SHIPPED -> target == Stage.ARRIVED;
                    case ARRIVED -> target == Stage.PASSED || target == Stage.FAILED;
                    case PASSED -> target == Stage.ACCEPTED || target == Stage.FAILED;
                    case FAILED -> target == Stage.RETURNED;
                    default -> false;
                };
        require(allowed, "На текущем этапе поставки это действие недоступно");
        if (target == Stage.PASSED || target == Stage.ACCEPTED)
            require(
                    items.stream().noneMatch(i -> i.expiry.isBefore(today)),
                    "Срок истёк. Отклоните поставку");
        stage = target;
    }
}
