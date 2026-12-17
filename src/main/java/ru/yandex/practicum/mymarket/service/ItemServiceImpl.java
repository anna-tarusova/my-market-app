package ru.yandex.practicum.mymarket.service;

import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.mymarket.dto.Paging;
import ru.yandex.practicum.mymarket.entity.Item;
import ru.yandex.practicum.mymarket.repository.ItemRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ItemServiceImpl implements ItemService {

    private final ItemRepository itemRepository;

    public ItemServiceImpl(ItemRepository itemRepository) {
        this.itemRepository = itemRepository;
    }

    @Override
    public Map<String, Object> getItemsPage(String search, String sort, Integer pageNumber, Integer pageSize) {
        // Обработка дефолтных значений
        if (pageNumber == null || pageNumber < 1) pageNumber = 1;
        if (pageSize == null || pageSize < 1) pageSize = 5;
        if (sort == null || sort.isEmpty()) sort = "NO";

        int springPageNumber = pageNumber - 1;

        Sort springSort = Sort.unsorted();
        if ("ALPHA".equalsIgnoreCase(sort)) {
            springSort = Sort.by(Sort.Direction.ASC, "title");
        } else if ("PRICE".equalsIgnoreCase(sort)) {
            springSort = Sort.by(Sort.Direction.ASC, "price");
        }

        Pageable pageable = PageRequest.of(springPageNumber, pageSize, springSort);

        // Получение данных из БД
        Page<Item> itemPage;
        if (search != null && !search.trim().isEmpty()) {
            itemPage = itemRepository.findByTitleContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
                    search.trim(), search.trim(), pageable
            );
        } else {
            itemPage = itemRepository.findAll(pageable);
        }

        // Превращение плоского списка в "список списков по 3 товара"
        List<Item> items = itemPage.getContent();
        List<List<Item>> groupedItems = groupItemsByThree(items);

        // Создание объекта Paging
        Paging paging = new Paging(
                pageSize,
                pageNumber,
                pageNumber > 1,
                pageNumber < itemPage.getTotalPages()
        );

        // Сборка результата
        Map<String, Object> result = new HashMap<>();
        result.put("items", groupedItems);
        result.put("search", search != null ? search : "");
        result.put("sort", sort);
        result.put("paging", paging);

        return result;
    }

    @Override
    @Transactional
    public void updateItemCount(Long id, String action) {
        Item item = itemRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Товар с id " + id + " не найден"));

        if ("MINUS".equalsIgnoreCase(action)) {
            if (item.getCount() > 0) {
                item.setCount(item.getCount() - 1);
            }
        } else if ("PLUS".equalsIgnoreCase(action)) {
            item.setCount(item.getCount() + 1);
        } else if ("DELETE".equalsIgnoreCase(action)) {
            item.setCount(0);
        } else {
            throw new IllegalArgumentException("Неизвестное действие: " + action);
        }

        itemRepository.save(item);
    }

    @Override
    public Item getItemById(Long id) {
        return itemRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Товар с id " + id + " не найден"));
    }

    @Override
    public Map<String, Object> getCartItems() {
        List<Item> cartItems = itemRepository.findByCountGreaterThan(0);

        long total = cartItems.stream()
                .mapToLong(item -> item.getPrice() * item.getCount())
                .sum();

        // Собираем результат
        Map<String, Object> result = new HashMap<>();
        result.put("items", cartItems);
        result.put("total", total);

        return result;
    }

    /**
     * Группирует товары по 3 в строку.
     * Если в последней строке меньше 3 товаров, добавляет заглушки (id = -1).
     */
    private List<List<Item>> groupItemsByThree(List<Item> items) {
        List<List<Item>> result = new ArrayList<>();

        for (int i = 0; i < items.size(); i += 3) {
            List<Item> row = new ArrayList<>();

            for (int j = 0; j < 3; j++) {
                if (i + j < items.size()) {
                    row.add(items.get(i + j));
                } else {
                    // Добавляем заглушку
                    Item stub = new Item();
                    stub.setId(-1);
                    row.add(stub);
                }
            }

            result.add(row);
        }

        return result;
    }
}
