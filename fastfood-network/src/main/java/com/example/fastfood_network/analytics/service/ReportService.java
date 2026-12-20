package com.example.fastfood_network.analytics.service;

import com.example.fastfood_network.analytics.model.CompletedOrdersStats;
import com.example.fastfood_network.analytics.repository.AnalyticsRepository;
import com.example.fastfood_network.shared.model.Rule;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;

@Service
public class ReportService {
    private final AnalyticsRepository analytics;
    private final Clock clock;

    public ReportService(AnalyticsRepository analytics, Clock clock) {
        this.analytics = analytics;
        this.clock = clock;
    }

    public CompletedOrdersStats query(LocalDate from, LocalDate to) {
        Rule.require(!from.isAfter(to), "Проверьте период");
        return analytics.report(
                from.atStartOfDay(clock.getZone()).toInstant().toEpochMilli(),
                to.plusDays(1).atStartOfDay(clock.getZone()).toInstant().toEpochMilli());
    }
}
