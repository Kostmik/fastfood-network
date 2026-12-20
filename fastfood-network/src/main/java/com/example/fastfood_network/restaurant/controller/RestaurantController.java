package com.example.fastfood_network.restaurant.controller;

import com.example.fastfood_network.restaurant.service.RestaurantStateService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RestaurantController {
    private final RestaurantStateService restaurant;

    public RestaurantController(RestaurantStateService restaurant) {
        this.restaurant = restaurant;
    }

    @GetMapping("/api/state")
    public RestaurantStateService.State state() {
        return restaurant.snapshot();
    }
}
