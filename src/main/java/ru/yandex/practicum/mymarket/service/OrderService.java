package ru.yandex.practicum.mymarket.service;

import java.util.Map;

public interface OrderService {
    Map<String, Object> getAllOrders();
    Map<String, Object> getOrderById(Long id);
    Long createOrderFromCart();
}
