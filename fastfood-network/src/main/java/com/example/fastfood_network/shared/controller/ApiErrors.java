package com.example.fastfood_network.shared.controller;

import com.example.fastfood_network.shared.model.Rule;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiErrors {
    @ExceptionHandler(Rule.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String invalid(Rule ex) {
        return ex.getMessage();
    }

    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public String offline(IllegalStateException ex) {
        return "Не удалось выполнить операцию. Проверьте состояние баз данных.";
    }
}
