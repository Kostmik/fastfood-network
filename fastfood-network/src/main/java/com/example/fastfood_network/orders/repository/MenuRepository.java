package com.example.fastfood_network.orders.repository;

import com.example.fastfood_network.orders.model.Order;
import com.example.fastfood_network.shared.model.CatalogName;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.Map;

@Repository
public class MenuRepository {
    private final JdbcTemplate db;

    public MenuRepository(JdbcTemplate db) {
        this.db = db;
    }

    public void insert(String code, CatalogName name, int price, String image) {
        db.update(
                "insert into menu_dishes(code, name, name_key, price, image) values (?,?,?,?,?)",
                code,
                name.value(),
                name.key(),
                price,
                image);
    }

    public boolean hasEntries() {
        return Boolean.TRUE.equals(
                db.queryForObject("select exists(select 1 from menu_dishes)", Boolean.class));
    }

    public boolean update(String code, CatalogName title, int price, String image) {
        return db.update(
                        """
                        update menu_dishes set name = ?, name_key = ?, price = ?, image = ?
                        where code = ? and removed = false
                        """,
                        title.value(),
                        title.key(),
                        price,
                        image,
                        code)
                == 1;
    }

    public boolean remove(String code) {
        return db.update(
                        "update menu_dishes set removed = true, name_key = null where code = ? and"
                            + " removed = false",
                        code)
                == 1;
    }

    public Order.Dish find(String code) {
        return db
                .query(
                        "select name, price, image from menu_dishes where code = ? and removed ="
                            + " false",
                        (row, index) ->
                                new Order.Dish(
                                        row.getString("name"),
                                        row.getInt("price"),
                                        row.getString("image")),
                        code)
                .stream()
                .findFirst()
                .orElse(null);
    }

    public Map<String, Order.Dish> list() {
        Map<String, Order.Dish> dishes = new LinkedHashMap<>();
        db.query(
                "select code, name, price, image from menu_dishes where removed = false order by"
                    + " position_id",
                row -> {
                    dishes.put(
                            row.getString("code"),
                            new Order.Dish(
                                    row.getString("name"),
                                    row.getInt("price"),
                                    row.getString("image")));
                });
        return dishes;
    }
}
