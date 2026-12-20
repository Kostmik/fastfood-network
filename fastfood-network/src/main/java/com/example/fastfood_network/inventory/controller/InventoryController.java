package com.example.fastfood_network.inventory.controller;

import com.example.fastfood_network.inventory.service.InventoryService;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api")
public class InventoryController {
    private final InventoryService inventory;

    public InventoryController(InventoryService inventory) {
        this.inventory = inventory;
    }

    @PostMapping("/stocks")
    public long registerProduct(@RequestParam String name) {
        return inventory.registerProduct(name);
    }

    @PostMapping("/stocks/{id}/consume")
    public void consume(@PathVariable long id, @RequestParam BigDecimal kg) {
        inventory.consume(id, kg);
    }

    @PostMapping("/stocks/{id}/count")
    public void count(
            @PathVariable long id, @RequestParam String key, @RequestParam BigDecimal kg) {
        inventory.count(id, key, kg);
    }

    @PostMapping("/stocks/{id}/adjust")
    public void adjust(@PathVariable long id, @RequestParam String key) {
        inventory.adjust(id, key);
    }

    @PostMapping("/stocks/{id}/discard")
    public void discard(@PathVariable long id, @RequestParam String key) {
        inventory.discard(id, key);
    }
}
