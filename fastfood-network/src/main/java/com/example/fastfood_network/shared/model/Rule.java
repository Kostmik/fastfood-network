package com.example.fastfood_network.shared.model;

import java.math.BigDecimal;

public class Rule extends RuntimeException {
    public Rule(String message) {
        super(message);
    }

    public static void require(boolean valid, String message) {
        if (!valid) throw new Rule(message);
    }

    public static void quantity(BigDecimal kg, boolean allowZero) {
        require(
                kg != null
                        && kg.scale() <= 3
                        && kg.compareTo(BigDecimal.valueOf(100000)) <= 0
                        && kg.signum() >= (allowZero ? 0 : 1),
                "Проверьте количество в кг (до трёх знаков после запятой)");
    }
}
