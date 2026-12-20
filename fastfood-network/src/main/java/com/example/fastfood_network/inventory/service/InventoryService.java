package com.example.fastfood_network.inventory.service;

import com.example.fastfood_network.inventory.model.Stock;
import com.example.fastfood_network.inventory.repository.StockRepository;
import com.example.fastfood_network.shared.model.CatalogName;
import com.example.fastfood_network.shared.model.Rule;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;

@Service
@Transactional
public class InventoryService implements StockReceiving {
    private final StockRepository stocks;
    private final Clock clock;
    public static final BigDecimal LIMIT = BigDecimal.valueOf(2);

    public InventoryService(StockRepository stocks, Clock clock) {
        this.stocks = stocks;
        this.clock = clock;
    }

    public long registerProduct(String name) {
        CatalogName product = new CatalogName(name);
        try {
            return stocks.insert(new Stock(product.value()));
        } catch (DuplicateKeyException duplicate) {
            throw new Rule("Такой продукт уже есть на складе или в архиве");
        }
    }

    public String lockProduct(long id) {
        return stocks.lock(id).getProduct();
    }

    public void rename(long id, String name) {
        CatalogName title = new CatalogName(name);
        Stock stock = stocks.lock(id);
        try {
            stock.rename(title.value());
            stocks.saveRenamed(id, stock);
        } catch (DuplicateKeyException duplicate) {
            throw new Rule("Такой продукт уже есть на складе или в архиве");
        }
    }

    public void archive(long id) {
        stocks.archive(id);
    }

    public void restore(long id) {
        Rule.require(stocks.restore(id), "В архиве нет такого продукта");
    }

    @Transactional(readOnly = true)
    public Map<Long, String> archived() {
        return stocks.archived();
    }

    public record Balance(
            String product,
            BigDecimal available,
            boolean critical,
            Map<String, Stock.Batch> batches) {}

    @Transactional(readOnly = true)
    public Map<Long, Balance> balances() {
        LocalDate today = LocalDate.now(clock);
        Map<Long, Balance> balances = new TreeMap<>();
        stocks.list()
                .forEach(
                        (id, stock) -> {
                            BigDecimal available = stock.available(today);
                            balances.put(
                                    id,
                                    new Balance(
                                            stock.getProduct(),
                                            available,
                                            available.compareTo(LIMIT) <= 0,
                                            stock.getBatches()));
                        });
        return balances;
    }

    @Override
    public boolean hasProduct(String product) {
        // Добавление строки закупки и изменение карточки блокируют один и тот же продукт.
        return stocks.lockByName(product);
    }

    @Override
    public void receive(long deliveryId, List<StockReceiving.Line> lines) {
        Map<String, Long> productIds = new HashMap<>();
        stocks.list().forEach((id, stock) -> productIds.put(stock.getProduct(), id));
        // Один и тот же порядок блокировок для поставок с пересекающимися продуктами.
        Set<Long> ids = new TreeSet<>();
        for (var line : lines) {
            Long id = productIds.get(line.product());
            Rule.require(id != null, "Неизвестный продукт");
            ids.add(id);
        }
        Map<Long, Stock> locked = new LinkedHashMap<>();
        for (long id : ids) {
            locked.put(id, stocks.lock(id));
        }
        int lineNumber = 0;
        for (var line : lines) {
            Stock stock = locked.get(productIds.get(line.product()));
            stock.receive(deliveryId + "-" + (++lineNumber), line.expiry(), line.kg());
        }
        locked.forEach(stocks::save);
    }

    public void consume(long id, BigDecimal kg) {
        update(id, stock -> stock.consume(kg, LocalDate.now(clock)));
    }

    public void count(long id, String key, BigDecimal kg) {
        update(id, stock -> stock.count(key, kg));
    }

    public void adjust(long id, String key) {
        update(id, stock -> stock.adjust(key));
    }

    public void discard(long id, String key) {
        update(id, stock -> stock.discard(key, LocalDate.now(clock)));
    }

    private void update(long id, Consumer<Stock> change) {
        Stock stock = stocks.lock(id);
        change.accept(stock);
        stocks.save(id, stock);
    }
}
