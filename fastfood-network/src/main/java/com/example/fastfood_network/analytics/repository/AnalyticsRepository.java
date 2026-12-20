package com.example.fastfood_network.analytics.repository;

import com.example.fastfood_network.analytics.model.CompletedOrdersStats;
import com.example.fastfood_network.shared.model.CustomerOrderCompleted;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Repository
public class AnalyticsRepository {
    private final HttpClient client =
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
    private final String url, user, password;

    public AnalyticsRepository(
            @Value("${analytics.url}") String url,
            @Value("${analytics.user}") String user,
            @Value("${analytics.password}") String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    private String execute(String sql) {
        var request =
                HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(4))
                        .header("X-ClickHouse-User", user)
                        .header("X-ClickHouse-Key", password)
                        .POST(HttpRequest.BodyPublishers.ofString(sql))
                        .build();
        try {
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) throw new IllegalStateException(response.body());
            return response.body().strip();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private void ensureSchema() {
        execute(
                """
                CREATE TABLE IF NOT EXISTS completed_orders (
                  id UInt64, issued Int64, amount UInt64
                ) ENGINE = ReplacingMergeTree ORDER BY id
                """);
    }

    public void project(CustomerOrderCompleted event) {
        ensureSchema();
        execute(
                "INSERT INTO completed_orders VALUES (%d,%d,%d)"
                        .formatted(event.id(), event.issued(), event.amount()));
    }

    public CompletedOrdersStats report(long start, long end) {
        ensureSchema();
        String[] row =
                execute(
                                """
                                SELECT count(), sum(amount) FROM completed_orders FINAL
                                WHERE issued >= %d AND issued < %d FORMAT TabSeparated
                                """
                                        .formatted(start, end))
                        .split("\t");
        return new CompletedOrdersStats(Long.parseLong(row[0]), Long.parseLong(row[1]));
    }
}
