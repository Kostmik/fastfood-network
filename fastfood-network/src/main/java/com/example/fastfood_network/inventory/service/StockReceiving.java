package com.example.fastfood_network.inventory.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface StockReceiving {
    record Line(String product, BigDecimal kg, LocalDate expiry) {}

    boolean hasProduct(String product);

    void receive(long deliveryId, List<Line> lines);
}
