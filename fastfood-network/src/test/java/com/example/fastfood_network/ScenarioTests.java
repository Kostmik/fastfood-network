package com.example.fastfood_network;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.fastfood_network.analytics.repository.AnalyticsRepository;
import com.example.fastfood_network.analytics.service.CompletionPublisher;
import com.example.fastfood_network.inventory.model.Stock;
import com.example.fastfood_network.inventory.service.InventoryService;
import com.example.fastfood_network.orders.model.Order;
import com.example.fastfood_network.orders.service.OrderService;
import com.example.fastfood_network.purchasing.model.Purchase;
import com.example.fastfood_network.purchasing.service.PurchaseService;
import com.example.fastfood_network.shared.model.Rule;
import com.example.fastfood_network.shared.repository.OutboxRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

@SpringBootTest
@Transactional
class ScenarioTests {
    @Autowired OrderService orders;
    @Autowired PurchaseService purchases;
    @Autowired InventoryService inventory;
    @Autowired OutboxRepository queue;
    @Autowired Clock clock;

    @Test
    void multipleLinesOfSameProductAreReceivedOnce() {
        long id = purchases.create("АгроФуд");
        LocalDate today = LocalDate.now(clock);
        purchases.add(id, new Purchase.Item("Сыр", BigDecimal.ONE, today));
        purchases.add(id, new Purchase.Item("Сыр", BigDecimal.TEN, today.plusDays(2)));
        for (var stage :
                java.util.List.of(
                        Purchase.Stage.SENT,
                        Purchase.Stage.CONFIRMED,
                        Purchase.Stage.SHIPPED,
                        Purchase.Stage.ARRIVED,
                        Purchase.Stage.PASSED,
                        Purchase.Stage.ACCEPTED,
                        Purchase.Stage.ACCEPTED)) {
            purchases.advance(id, stage);
        }
        assertEquals(BigDecimal.valueOf(12), cheese().available());
        assertEquals(today, cheese().batches().get(id + "-1").getExpiry());
        assertEquals(today.plusDays(2), cheese().batches().get(id + "-2").getExpiry());
    }

    @Test
    void fefoAndCount() {
        var stock = new Stock("Тест");
        var today = LocalDate.now(clock);
        stock.receive("old", today.minusDays(1), BigDecimal.TEN);
        stock.receive("second", today.plusDays(2), BigDecimal.valueOf(4));
        stock.receive("first", today, BigDecimal.valueOf(3));
        stock.count("second", BigDecimal.ONE);
        assertThrows(Rule.class, () -> stock.consume(BigDecimal.ZERO, today));
        assertThrows(Rule.class, () -> stock.consume(BigDecimal.TEN, today));
        assertEquals(BigDecimal.valueOf(7), stock.available(today));
        stock.consume(BigDecimal.valueOf(5), today);
        assertEquals(BigDecimal.ZERO, stock.getBatches().get("first").getKg());
        assertEquals(BigDecimal.valueOf(2), stock.getBatches().get("second").getKg());
        assertThrows(Rule.class, () -> stock.adjust("second"));
        stock.count("second", BigDecimal.ONE);
        stock.adjust("second");
        assertEquals(BigDecimal.ONE, stock.available(today));
        stock.discard("old", today);
        assertEquals(BigDecimal.ZERO, stock.getBatches().get("old").getKg());
        assertThrows(Rule.class, () -> stock.discard("second", today));
    }

    private long arrival() {
        long id = purchases.create("АгроФуд");
        purchases.add(id, new Purchase.Item("Сыр", BigDecimal.TEN, LocalDate.now(clock)));
        for (String stage : new String[] {"SENT", "CONFIRMED", "SHIPPED", "ARRIVED"})
            purchases.advance(id, Purchase.Stage.valueOf(stage));
        return id;
    }

    private InventoryService.Balance cheese() {
        return inventory.balances().values().stream()
                .filter(b -> b.product().equals("Сыр"))
                .findFirst()
                .orElseThrow();
    }

    @Test
    void acceptanceAndReturn() {
        assertTrue(cheese().critical());
        long rejected = arrival();
        purchases.advance(rejected, Purchase.Stage.FAILED);
        purchases.advance(rejected, Purchase.Stage.RETURNED);
        assertEquals(BigDecimal.ONE, cheese().available());
        long id = arrival();
        purchases.advance(id, Purchase.Stage.PASSED);
        purchases.advance(id, Purchase.Stage.ACCEPTED);
        purchases.advance(id, Purchase.Stage.ACCEPTED);
        assertEquals(BigDecimal.valueOf(11), cheese().available());
        assertFalse(cheese().critical());
    }

    @Test
    void supplierAndInspection() {
        Purchase p = new Purchase("АгроФуд");
        var today = LocalDate.now(clock);
        assertThrows(Rule.class, () -> p.advance(Purchase.Stage.SENT, today));
        p.add(new Purchase.Item("Сыр", BigDecimal.ONE, today), today);
        p.advance(Purchase.Stage.SENT, today);
        p.advance(Purchase.Stage.REFUSED, today);
        assertThrows(Rule.class, () -> p.advance(Purchase.Stage.SHIPPED, today));
        long uninspected = arrival();

        Purchase arrived = purchases.list().get(uninspected);
        assertThrows(Rule.class, () -> arrived.advance(Purchase.Stage.ACCEPTED, today));
    }

    @Test
    void kitchenRules() {
        var order = new Order(LocalDateTime.now(clock));
        var now = LocalDateTime.now(clock);
        var dish = new Order.Dish("A", 100);
        assertThrows(Rule.class, () -> order.submit(now));
        order.edit("a", dish, 2);
        order.edit("a", dish, 0);
        assertTrue(order.getLines().isEmpty());
        order.edit("a", dish, 1);
        order.edit("b", dish, 1);
        order.submit(now);
        assertThrows(Rule.class, () -> order.edit("a", dish, 3));
        order.startCooking(now);
        assertThrows(Rule.class, () -> order.cancel(now));
        order.markReady("a", now);
        assertThrows(Rule.class, () -> order.complete(now));
        order.markReady("b", now);
        order.complete(now);
        assertThrows(Rule.class, () -> order.complete(now));
    }

    @Test
    void cancelBeforeCooking() {
        long id = orders.create();
        orders.edit(id, "cola", 1);
        orders.submit(id);
        orders.cancel(id);
        assertEquals(Order.Stage.CANCELLED, orders.list().get(id).getStage());
        assertEquals(0, queue.count());
    }

    @Test
    void retryAfterFailure() {
        long id = orders.create();
        orders.edit(id, "burger", 2);
        orders.submit(id);
        orders.startCooking(id);
        orders.markReady(id, "burger");
        orders.complete(id);
        var fact = queue.pending().getFirst();
        assertEquals(580, fact.amount());
        var destination = mock(AnalyticsRepository.class);
        doThrow(new IllegalStateException()).doNothing().when(destination).project(fact);
        var report = new CompletionPublisher(queue, destination);
        assertThrows(IllegalStateException.class, () -> report.sync(false));
        assertEquals(1, report.pending());
        report.sync(false);
        assertEquals(0, report.pending());
        verify(destination, times(2)).project(fact);
    }
}
