package com.example.fastfood_network.analytics.service;

import com.example.fastfood_network.analytics.repository.AnalyticsRepository;
import com.example.fastfood_network.shared.repository.OutboxRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class CompletionPublisher {
    private final OutboxRepository outbox;
    private final AnalyticsRepository analytics;

    @Value("${sync.enabled:true}")
    private boolean enabled;

    public CompletionPublisher(OutboxRepository outbox, AnalyticsRepository analytics) {
        this.outbox = outbox;
        this.analytics = analytics;
    }

    @Scheduled(fixedDelay = 5000)
    public void tick() {
        if (!enabled) return;
        try {
            sync(false);
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger(getClass())
                    .warn("Синхронизация отложена: {}", e.toString());
        }
    }

    public synchronized void sync(boolean replay) {
        if (replay) outbox.replay();
        for (var fact : outbox.pending()) {
            analytics.project(fact);
            outbox.mark(fact.id());
        }
    }

    public int pending() {
        return outbox.count();
    }
}
