package com.example.fastfood_network.shared.repository;

import com.example.fastfood_network.shared.model.Rule;
import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public abstract class DocumentRepository<T> {
    private final JdbcTemplate db;
    private final ObjectMapper mapper;
    private final Class<T> type;
    private final String kind;

    protected DocumentRepository(JdbcTemplate db, ObjectMapper mapper, Class<T> type, String kind) {
        this.db = db;
        // Снимки восстанавливаются из полей без публичных сеттеров у агрегатов.
        this.mapper =
                mapper.copy().setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);
        this.type = type;
        this.kind = kind;
    }

    private String encode(T value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (JsonProcessingException error) {
            throw new IllegalStateException("Ошибка записи " + kind, error);
        }
    }

    protected T decode(String json) {
        try {
            return mapper.readValue(json, type);
        } catch (JsonProcessingException error) {
            throw new IllegalStateException("Ошибка чтения " + kind, error);
        }
    }

    public long insert(T value) {
        var keys = new GeneratedKeyHolder();
        db.update(
                connection -> {
                    var statement =
                            connection.prepareStatement(
                                    "insert into documents(kind,body) values (?,?)",
                                    new String[] {"id"});
                    statement.setString(1, kind);
                    statement.setString(2, encode(value));
                    return statement;
                },
                keys);
        return Objects.requireNonNull(keys.getKey()).longValue();
    }

    public T lock(long id) {
        return db
                .query(
                        "select body from documents where id=? and kind=? for update",
                        (row, index) -> decode(row.getString("body")),
                        id,
                        kind)
                .stream()
                .findFirst()
                .orElseThrow(() -> new Rule("Запись не найдена"));
    }

    public void save(long id, T value) {
        int updated =
                db.update(
                        "update documents set body=? where id=? and kind=?",
                        encode(value),
                        id,
                        kind);
        Rule.require(updated == 1, "Запись не найдена");
    }

    public Map<Long, T> list() {
        Map<Long, T> result = new LinkedHashMap<>();
        db.query(
                "select id,body from documents where kind=? order by id desc",
                row -> {
                    result.put(row.getLong("id"), decode(row.getString("body")));
                },
                kind);
        return result;
    }
}
