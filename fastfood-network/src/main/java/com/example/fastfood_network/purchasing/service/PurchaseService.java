package com.example.fastfood_network.purchasing.service;

import com.example.fastfood_network.inventory.service.StockReceiving;
import com.example.fastfood_network.purchasing.model.Purchase;
import com.example.fastfood_network.purchasing.repository.PurchaseRepository;
import com.example.fastfood_network.shared.model.Rule;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class PurchaseService {
    private final PurchaseRepository purchases;
    private final Suppliers suppliers;
    private final StockReceiving inventory;
    private final Clock clock;

    public PurchaseService(
            PurchaseRepository purchases,
            Suppliers suppliers,
            StockReceiving inventory,
            Clock clock) {
        this.purchases = purchases;
        this.suppliers = suppliers;
        this.inventory = inventory;
        this.clock = clock;
    }

    public List<String> suppliers() {
        return suppliers.list();
    }

    public long create(String supplier) {
        Rule.require(
                supplier != null && suppliers.list().contains(supplier), "Выберите поставщика");
        return purchases.insert(new Purchase(supplier));
    }

    public void add(long id, Purchase.Item item) {
        Purchase purchase = purchases.lock(id);
        Rule.require(inventory.hasProduct(item.product()), "Неизвестный продукт");
        purchase.add(item, LocalDate.now(clock));
        purchases.save(id, purchase);
    }

    public void advance(long id, Purchase.Stage target) {
        Purchase purchase = purchases.lock(id);
        if (purchase.getStage() == Purchase.Stage.ACCEPTED && target == Purchase.Stage.ACCEPTED) {
            return;
        }
        purchase.advance(target, LocalDate.now(clock));
        if (target == Purchase.Stage.ACCEPTED) {
            List<StockReceiving.Line> lines =
                    purchase.getItems().stream()
                            .map(
                                    item ->
                                            new StockReceiving.Line(
                                                    item.product(), item.kg(), item.expiry()))
                            .toList();
            inventory.receive(id, lines);
        }
        purchases.save(id, purchase);
    }

    @Transactional(readOnly = true)
    public void checkProductNotInUse(String product) {
        purchases
                .list()
                .forEach(
                        (id, purchase) ->
                                Rule.require(
                                        !purchase.needsProduct(product),
                                        "Сначала завершите закупку № "
                                                + id
                                                + " с продуктом «"
                                                + product
                                                + "»"));
    }

    @Transactional(readOnly = true)
    public Map<Long, Purchase> list() {
        return purchases.list();
    }
}
