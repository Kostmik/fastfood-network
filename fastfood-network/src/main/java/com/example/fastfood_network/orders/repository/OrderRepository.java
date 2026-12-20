package com.example.fastfood_network.orders.repository;

import com.example.fastfood_network.orders.model.Order;
import com.example.fastfood_network.shared.repository.DocumentRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class OrderRepository extends DocumentRepository<Order> {
    public OrderRepository(JdbcTemplate db, ObjectMapper mapper) {
        super(db, mapper, Order.class, "Order");
    }
}
