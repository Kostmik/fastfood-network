package com.example.fastfood_network.inventory.repository;

import com.example.fastfood_network.inventory.model.Stock;
import com.example.fastfood_network.shared.model.CatalogName;
import com.example.fastfood_network.shared.repository.DocumentRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.Map;

@Repository
public class StockRepository extends DocumentRepository<Stock> {
    private final JdbcTemplate db;

    public StockRepository(JdbcTemplate db, ObjectMapper mapper) {
        super(db, mapper, Stock.class, "Stock");
        this.db = db;
    }

    @Override
    public long insert(Stock stock) {
        long id = super.insert(stock);
        indexProduct(id, stock);
        return id;
    }

    public void indexProduct(long id, Stock stock) {
        String key = new CatalogName(stock.getProduct()).key();
        db.update(
                "update documents set product_key = ? where id = ? and kind = 'Stock' and"
                        + " product_key is null",
                key,
                id);
    }

    public void saveRenamed(long id, Stock stock) {
        CatalogName name = new CatalogName(stock.getProduct());
        db.update(
                "update documents set product_key = ? where id = ? and kind = 'Stock'",
                name.key(),
                id);
        save(id, stock);
    }

    public boolean lockByName(String product) {
        return db.query(
                        "select body from documents where kind = 'Stock' and product_key = ? for"
                            + " update",
                        (row, index) -> decode(row.getString("body")).getProduct(),
                        new CatalogName(product).key())
                .contains(product);
    }

    public Map<Long, String> archived() {
        Map<Long, String> products = new LinkedHashMap<>();
        db.query(
                "select id, body from documents where kind = 'ArchivedStock' order by id",
                row -> {
                    products.put(row.getLong("id"), decode(row.getString("body")).getProduct());
                });
        return products;
    }

    public void archive(long id) {
        db.update(
                "update documents set kind = 'ArchivedStock' where id = ? and kind = 'Stock'", id);
    }

    public boolean restore(long id) {
        return db.update(
                        "update documents set kind = 'Stock' where id = ? and kind ="
                            + " 'ArchivedStock'",
                        id)
                == 1;
    }
}
