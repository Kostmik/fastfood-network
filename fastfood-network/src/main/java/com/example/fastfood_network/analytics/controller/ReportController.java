package com.example.fastfood_network.analytics.controller;

import com.example.fastfood_network.analytics.model.CompletedOrdersStats;
import com.example.fastfood_network.analytics.service.CompletionPublisher;
import com.example.fastfood_network.analytics.service.ReportService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api")
public class ReportController {
    private final CompletionPublisher publisher;
    private final ReportService reports;

    public ReportController(ReportService reports, CompletionPublisher publisher) {
        this.publisher = publisher;
        this.reports = reports;
    }

    @GetMapping("/report")
    public CompletedOrdersStats report(@RequestParam LocalDate from, @RequestParam LocalDate to) {
        return reports.query(from, to);
    }

    @PostMapping("/sync")
    public void sync(@RequestParam(defaultValue = "false") boolean replay) {
        publisher.sync(replay);
    }
}
