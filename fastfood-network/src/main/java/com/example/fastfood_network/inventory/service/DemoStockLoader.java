package com.example.fastfood_network.inventory.service;

import com.example.fastfood_network.inventory.model.Stock;
import com.example.fastfood_network.inventory.repository.StockRepository;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Component
public class DemoStockLoader implements ApplicationRunner {
    private final StockRepository stocks;
    private final Clock clock;

    public DemoStockLoader(StockRepository stocks, Clock clock) {
        this.stocks = stocks;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        var existing = stocks.list();
        if (!existing.isEmpty()) {
            // Заполняем ключи для складских карточек, созданных до появления каталога.
            existing.forEach(stocks::indexProduct);
            return;
        }
        LocalDate now = LocalDate.now(clock);
        if (!stocks.archived().isEmpty()) return;
        for (String product : List.of("Говядина", "Картофель", "Сыр", "Томаты", "Курица")) {
            Stock stock = new Stock(product);
            stock.receive("A", now.plusDays(2), BigDecimal.valueOf(product.equals("Сыр") ? 1 : 3));
            if (!product.equals("Сыр")) stock.receive("B", now.plusDays(5), BigDecimal.valueOf(4));
            if (product.equals("Томаты")) stock.receive("C", now.minusDays(1), BigDecimal.ONE);
            stocks.insert(stock);
        }
    }
}
