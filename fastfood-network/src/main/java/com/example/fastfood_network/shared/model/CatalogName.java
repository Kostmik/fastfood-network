package com.example.fastfood_network.shared.model;

import java.util.Locale;

public record CatalogName(String value) {
    public CatalogName {
        Rule.require(value != null, "Укажите название");
        value = value.replaceAll("(?U)\\s+", " ").strip();
        Rule.require(!value.isEmpty() && value.length() <= 80, "Введите название до 80 символов");
    }

    public String key() {
        return value.toLowerCase(Locale.ROOT);
    }
}
