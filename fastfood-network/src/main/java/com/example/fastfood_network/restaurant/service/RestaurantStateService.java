package com.example.fastfood_network.restaurant.service;

import com.example.fastfood_network.analytics.service.CompletionPublisher;
import com.example.fastfood_network.inventory.service.InventoryService;
import com.example.fastfood_network.orders.model.Order;
import com.example.fastfood_network.orders.service.OrderService;
import com.example.fastfood_network.purchasing.model.Purchase;
import com.example.fastfood_network.purchasing.service.PurchaseService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class RestaurantStateService {
    public record State(
            Map<Long, Order> orders,
            Map<Long, Purchase> purchases,
            Map<Long, InventoryService.Balance> stocks,
            Map<Long, String> archivedProducts,
            Map<String, Order.Dish> menu,
            List<String> suppliers,
            LocalDate today,
            int pending,
            BigDecimal limit) {}

    private final OrderService orders;
    private final PurchaseService purchases;
    private final InventoryService inventory;
    private final CompletionPublisher publisher;
    private final Clock clock;

    public RestaurantStateService(
            OrderService orders,
            PurchaseService purchases,
            InventoryService inventory,
            CompletionPublisher publisher,
            Clock clock) {
        this.orders = orders;
        this.purchases = purchases;
        this.inventory = inventory;
        this.publisher = publisher;
        this.clock = clock;
    }

    // Приёмка и остатки должны попасть на экран из одного снимка БД.
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public State snapshot() {
        return new State(
                orders.list(),
                purchases.list(),
                inventory.balances(),
                inventory.archived(),
                orders.menu(),
                purchases.suppliers(),
                LocalDate.now(clock),
                publisher.pending(),
                InventoryService.LIMIT);
    }
}
