package com.example.fastfood_network.purchasing.service;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class Suppliers {
    public List<String> list() {
        return List.of("АгроФуд", "Ферма № 7", "Север Трейд");
    }
}
