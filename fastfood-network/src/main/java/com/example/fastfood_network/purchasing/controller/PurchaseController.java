package com.example.fastfood_network.purchasing.controller;

import com.example.fastfood_network.purchasing.model.Purchase;
import com.example.fastfood_network.purchasing.service.PurchaseService;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;

@RestController
@RequestMapping("/api")
public class PurchaseController {
    private final PurchaseService purchases;

    public PurchaseController(PurchaseService purchases) {
        this.purchases = purchases;
    }

    @PostMapping("/purchases")
    public long newPurchase(@RequestParam String supplier) {
        return purchases.create(supplier);
    }

    @PostMapping("/purchases/{id}/items")
    public void add(
            @PathVariable long id,
            @RequestParam String product,
            @RequestParam BigDecimal kg,
            @RequestParam LocalDate expiry) {
        purchases.add(id, new Purchase.Item(product, kg, expiry));
    }

    @PostMapping("/purchases/{id}/{stage}")
    public void purchase(@PathVariable long id, @PathVariable Purchase.Stage stage) {
        purchases.advance(id, stage);
    }
}
