package com.example.fastfood_network.restaurant.controller;

import com.example.fastfood_network.restaurant.service.ProductCatalogService;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stocks/{id}")
public class ProductCatalogController {
    private final ProductCatalogService products;

    public ProductCatalogController(ProductCatalogService products) {
        this.products = products;
    }

    @PutMapping
    public void rename(@PathVariable long id, @RequestParam String name) {
        products.rename(id, name);
    }

    @DeleteMapping
    public void remove(@PathVariable long id) {
        products.remove(id);
    }

    @PostMapping("/restore")
    public void restore(@PathVariable long id) {
        products.restore(id);
    }
}
