package ru.yandex.practicum.mymarket.service;

import ru.yandex.practicum.mymarket.entity.Item;

import java.util.Map;

public interface ItemService {
    Map<String, Object> getItemsPage(String search, String sort, Integer pageNumber, Integer pageSize);
    void updateItemCount(Long id, String action);
    Item getItemById(Long id);
    Map<String, Object> getCartItems();
}
