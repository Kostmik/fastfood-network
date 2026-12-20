package com.example.fastfood_network.shared.repository;

import com.example.fastfood_network.shared.model.CustomerOrderCompleted;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class OutboxRepository {
    private final JdbcTemplate db;

    public OutboxRepository(JdbcTemplate db) {
        this.db = db;
    }

    public void append(CustomerOrderCompleted fact) {
        db.update(
                "insert into completion_outbox(id,issued,amount) values (?,?,?)",
                fact.id(),
                fact.issued(),
                fact.amount());
    }

    public List<CustomerOrderCompleted> pending() {
        return db.query(
                "select id,issued,amount from completion_outbox where sent=false order by id limit"
                        + " 100",
                (rs, i) -> new CustomerOrderCompleted(rs.getLong(1), rs.getLong(2), rs.getLong(3)));
    }

    public void mark(long id) {
        db.update("update completion_outbox set sent=true where id=?", id);
    }

    public void replay() {
        db.update("update completion_outbox set sent=false");
    }

    public int count() {
        return db.queryForObject(
                "select count(*) from completion_outbox where sent=false", Integer.class);
    }
}
