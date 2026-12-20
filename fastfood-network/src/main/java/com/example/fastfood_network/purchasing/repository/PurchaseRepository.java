package com.example.fastfood_network.purchasing.repository;

import com.example.fastfood_network.purchasing.model.Purchase;
import com.example.fastfood_network.shared.repository.DocumentRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PurchaseRepository extends DocumentRepository<Purchase> {
    public PurchaseRepository(JdbcTemplate db, ObjectMapper mapper) {
        super(db, mapper, Purchase.class, "Purchase");
    }
}
