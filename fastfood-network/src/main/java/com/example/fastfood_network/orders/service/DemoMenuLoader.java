package com.example.fastfood_network.orders.service;

import com.example.fastfood_network.orders.repository.MenuRepository;
import com.example.fastfood_network.shared.model.CatalogName;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DemoMenuLoader implements ApplicationRunner {
    private final MenuRepository menu;

    public DemoMenuLoader(MenuRepository menu) {
        this.menu = menu;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (menu.hasEntries()) return;
        seed("burger", "Чизбургер", 290);
        seed("double", "Двойной гриль", 420);
        seed("fries", "Картофель фри", 140);
        seed("chicken", "Наггетсы", 210);
        seed("cola", "Кола", 110);
        seed("coffee", "Капучино", 160);
    }

    private void seed(String code, String name, int price) {
        menu.insert(code, new CatalogName(name), price, code);
    }
}
