package com.example.fastfood_network.orders.service;

import com.example.fastfood_network.orders.model.Order;
import com.example.fastfood_network.orders.repository.OrderRepository;
import com.example.fastfood_network.shared.model.CustomerOrderCompleted;
import com.example.fastfood_network.shared.model.Rule;
import com.example.fastfood_network.shared.repository.OutboxRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.function.Consumer;

@Service
@Transactional
public class OrderService {
    private final OrderRepository orders;
    private final OutboxRepository outbox;
    private final Menu menu;
    private final Clock clock;

    public OrderService(OrderRepository orders, OutboxRepository outbox, Menu menu, Clock clock) {
        this.orders = orders;
        this.outbox = outbox;
        this.menu = menu;
        this.clock = clock;
    }

    public long create() {
        return orders.insert(new Order(LocalDateTime.now(clock)));
    }

    public void edit(long id, String code, int quantity) {
        update(id, order -> order.edit(code, menu.find(code), quantity));
    }

    public void submit(long id) {
        update(
                id,
                order -> {
                    Map<String, Order.Dish> available = menu.dishes();
                    order.getLines()
                            .forEach(
                                    (code, line) -> {
                                        Order.Dish current = available.get(code);
                                        Rule.require(
                                                current != null,
                                                "Удалите из заказа недоступное блюдо «"
                                                        + line.dish().name()
                                                        + "»");
                                        Rule.require(
                                                current.price() == line.dish().price()
                                                        && current.name()
                                                                .equals(line.dish().name()),
                                                "Блюдо изменилось. Обновите позицию в черновике");
                                    });
                    order.submit(LocalDateTime.now(clock));
                });
    }

    public void startCooking(long id) {
        update(id, order -> order.startCooking(LocalDateTime.now(clock)));
    }

    public void markReady(long id, String code) {
        update(id, order -> order.markReady(code, LocalDateTime.now(clock)));
    }

    public void cancel(long id) {
        update(id, order -> order.cancel(LocalDateTime.now(clock)));
    }

    public void complete(long id) {
        Order order = orders.lock(id);
        Instant issued = clock.instant();
        order.complete(LocalDateTime.ofInstant(issued, clock.getZone()));
        orders.save(id, order);
        outbox.append(new CustomerOrderCompleted(id, issued.toEpochMilli(), order.total()));
    }

    private void update(long id, Consumer<Order> change) {
        Order order = orders.lock(id);
        change.accept(order);
        orders.save(id, order);
    }

    @Transactional(readOnly = true)
    public Map<Long, Order> list() {
        return orders.list();
    }

    public Map<String, Order.Dish> menu() {
        return menu.dishes();
    }
}
