package com.example.fastfood_network.inventory.model;

import static com.example.fastfood_network.shared.model.Rule.require;

import com.example.fastfood_network.shared.model.Rule;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Stock {
    private String product;
    private Map<String, Batch> batches = new LinkedHashMap<>();

    private Stock() {}

    public Stock(String product) {
        this.product = product;
    }

    public String getProduct() {
        return product;
    }

    public void rename(String name) {
        product = name;
    }

    public Map<String, Batch> getBatches() {
        return Collections.unmodifiableMap(batches);
    }

    public static final class Batch {
        private LocalDate expiry;
        private BigDecimal kg;
        private BigDecimal counted;
        private int revision;
        private int countedAt;

        private Batch() {}

        private Batch(LocalDate expiry, BigDecimal kg) {
            this.expiry = expiry;
            this.kg = kg;
            this.revision = 1;
        }

        public LocalDate getExpiry() {
            return expiry;
        }

        public BigDecimal getKg() {
            return kg;
        }

        public BigDecimal getCounted() {
            return counted;
        }

        public int getRevision() {
            return revision;
        }

        public int getCountedAt() {
            return countedAt;
        }

        private void change(BigDecimal quantity) {
            kg = quantity;
            revision++;
        }

        private boolean usableOn(LocalDate date) {
            return !expiry.isBefore(date) && kg.signum() > 0;
        }
    }

    public void receive(String key, LocalDate expiry, BigDecimal kg) {
        Rule.quantity(kg, false);
        require(expiry != null, "Не указан срок годности");
        batches.putIfAbsent(key, new Batch(expiry, kg));
    }

    public BigDecimal available(LocalDate today) {
        return batches.values().stream()
                .filter(batch -> batch.usableOn(today))
                .map(Batch::getKg)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public void consume(BigDecimal kg, LocalDate today) {
        Rule.quantity(kg, false);
        require(available(today).compareTo(kg) >= 0, "Недостаточно пригодного запаса");
        List<Batch> byExpiry =
                batches.values().stream()
                        .filter(batch -> batch.usableOn(today))
                        .sorted(Comparator.comparing(Batch::getExpiry))
                        .toList();
        BigDecimal remaining = kg;
        for (Batch batch : byExpiry) {
            BigDecimal used = batch.kg.min(remaining);
            batch.change(batch.kg.subtract(used));
            remaining = remaining.subtract(used);
            if (remaining.signum() == 0) break;
        }
    }

    public void count(String key, BigDecimal actual) {
        Rule.quantity(actual, true);
        Batch batch = batch(key);
        batch.counted = actual;
        batch.countedAt = batch.revision;
    }

    public void adjust(String key) {
        Batch batch = batch(key);
        require(batch.counted != null, "Сначала пересчитайте партию");
        require(batch.countedAt == batch.revision, "Остаток изменился. Повторите подсчёт");
        batch.change(batch.counted);
        batch.counted = null;
    }

    public void discard(String key, LocalDate today) {
        Batch batch = batch(key);
        require(
                batch.expiry.isBefore(today) && batch.kg.signum() > 0,
                "Списать можно только просроченный остаток");
        batch.change(BigDecimal.ZERO);
    }

    private Batch batch(String key) {
        Batch batch = batches.get(key);
        require(batch != null, "Партия не найдена");
        return batch;
    }
}
