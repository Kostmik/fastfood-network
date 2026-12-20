package com.example.fastfood_network.orders.service;

import com.example.fastfood_network.orders.model.Order;
import com.example.fastfood_network.orders.repository.MenuRepository;
import com.example.fastfood_network.shared.model.CatalogName;
import com.example.fastfood_network.shared.model.Rule;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class Menu {
    private static final Set<String> IMAGES =
            Set.of("burger", "double", "fries", "chicken", "cola", "coffee");
    private final MenuRepository repository;

    public Menu(MenuRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public String add(String name, int price, String image) {
        String code = UUID.randomUUID().toString();
        save(code, name, price, image, true);
        return code;
    }

    @Transactional
    public void update(String code, String name, int price, String image) {
        save(code, name, price, image, false);
    }

    @Transactional
    public void remove(String code) {
        Rule.require(repository.remove(code), "Блюдо уже удалено из меню");
    }

    private void save(String code, String name, int price, String image, boolean creating) {
        CatalogName title = new CatalogName(name);
        Rule.require(price > 0, "Цена должна быть положительной");
        Rule.require(image != null && IMAGES.contains(image), "Выберите изображение из галереи");
        try {
            if (creating) {
                repository.insert(code, title, price, image);
            } else {
                Rule.require(
                        repository.update(code, title, price, image), "Блюдо не найдено в меню");
            }
        } catch (DuplicateKeyException duplicate) {
            throw new Rule("Блюдо с таким названием уже есть в меню");
        }
    }

    public Order.Dish find(String code) {
        return repository.find(code);
    }

    public Map<String, Order.Dish> dishes() {
        return repository.list();
    }
}
