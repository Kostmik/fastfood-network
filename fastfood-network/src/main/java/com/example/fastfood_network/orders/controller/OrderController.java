package com.example.fastfood_network.orders.controller;

import com.example.fastfood_network.orders.service.OrderService;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class OrderController {
    private final OrderService orders;

    public OrderController(OrderService orders) {
        this.orders = orders;
    }

    @PostMapping("/orders")
    public long newOrder() {
        return orders.create();
    }

    @PostMapping("/orders/{id}/edit")
    public void edit(@PathVariable long id, @RequestParam String code, @RequestParam int quantity) {
        orders.edit(id, code, quantity);
    }

    @PostMapping("/orders/{id}/submit")
    public void submit(@PathVariable long id) {
        orders.submit(id);
    }

    @PostMapping("/orders/{id}/start")
    public void startCooking(@PathVariable long id) {
        orders.startCooking(id);
    }

    @PostMapping("/orders/{id}/ready")
    public void markReady(@PathVariable long id, @RequestParam String code) {
        orders.markReady(id, code);
    }

    @PostMapping("/orders/{id}/complete")
    public void complete(@PathVariable long id) {
        orders.complete(id);
    }

    @PostMapping("/orders/{id}/cancel")
    public void cancel(@PathVariable long id) {
        orders.cancel(id);
    }
}
