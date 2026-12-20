package com.example.fastfood_network.orders.controller;

import com.example.fastfood_network.orders.service.Menu;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class MenuController {
    private final Menu menu;

    public MenuController(Menu menu) {
        this.menu = menu;
    }

    @PostMapping("/api/menu")
    public Map<String, String> add(
            @RequestParam String name, @RequestParam int price, @RequestParam String image) {
        return Map.of("code", menu.add(name, price, image));
    }

    @PutMapping("/api/menu/{code}")
    public void update(
            @PathVariable String code,
            @RequestParam String name,
            @RequestParam int price,
            @RequestParam String image) {
        menu.update(code, name, price, image);
    }

    @DeleteMapping("/api/menu/{code}")
    public void remove(@PathVariable String code) {
        menu.remove(code);
    }
}
