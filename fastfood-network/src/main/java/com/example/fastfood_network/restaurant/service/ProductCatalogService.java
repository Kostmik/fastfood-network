package com.example.fastfood_network.restaurant.service;

import com.example.fastfood_network.inventory.service.InventoryService;
import com.example.fastfood_network.purchasing.service.PurchaseService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProductCatalogService {
    private final InventoryService inventory;
    private final PurchaseService purchases;

    public ProductCatalogService(InventoryService inventory, PurchaseService purchases) {
        this.inventory = inventory;
        this.purchases = purchases;
    }

    public void rename(long id, String name) {
        purchases.checkProductNotInUse(inventory.lockProduct(id));
        inventory.rename(id, name);
    }

    public void remove(long id) {
        purchases.checkProductNotInUse(inventory.lockProduct(id));
        inventory.archive(id);
    }

    public void restore(long id) {
        inventory.restore(id);
    }
}
