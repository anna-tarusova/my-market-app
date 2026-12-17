package ru.yandex.practicum.mymarket.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.mymarket.dto.ItemDto;
import ru.yandex.practicum.mymarket.entity.Item;
import ru.yandex.practicum.mymarket.entity.Order;
import ru.yandex.practicum.mymarket.entity.OrderItem;
import ru.yandex.practicum.mymarket.repository.ItemRepository;
import ru.yandex.practicum.mymarket.repository.OrderRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final ItemRepository itemRepository;

    public OrderServiceImpl(OrderRepository orderRepository, ItemRepository itemRepository) {
        this.orderRepository = orderRepository;
        this.itemRepository = itemRepository;
    }

    @Override
    public Map<String, Object> getAllOrders() {
        List<Order> orders = orderRepository.findAll();

        // Конвертируем Order в Map для удобства передачи в шаблон
        List<Map<String, Object>> orderDtos = new ArrayList<>();

        for (Order order : orders) {
            Map<String, Object> orderDto = new HashMap<>();
            orderDto.put("id", order.getId());
            orderDto.put("totalSum", order.getTotalSum());

            // Конвертируем OrderItem в ItemDto
            List<ItemDto> itemDtos = new ArrayList<>();
            for (OrderItem orderItem : order.getItems()) {
                ItemDto itemDto = new ItemDto(
                        orderItem.getItem().getId(),
                        orderItem.getItem().getTitle(),
                        orderItem.getPrice(),
                        orderItem.getCount()
                );
                itemDtos.add(itemDto);
            }

            orderDto.put("items", itemDtos);
            orderDtos.add(orderDto);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("orders", orderDtos);

        return result;
    }

    @Override
    public Map<String, Object> getOrderById(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Заказ с id " + id + " не найден"));

        Map<String, Object> orderDto = new HashMap<>();
        orderDto.put("id", order.getId());
        orderDto.put("totalSum", order.getTotalSum());

        // Конвертируем OrderItem в ItemDto
        List<ItemDto> itemDtos = new ArrayList<>();
        for (OrderItem orderItem : order.getItems()) {
            ItemDto itemDto = new ItemDto(
                    orderItem.getItem().getId(),
                    orderItem.getItem().getTitle(),
                    orderItem.getPrice(),
                    orderItem.getCount()
            );
            itemDtos.add(itemDto);
        }

        orderDto.put("items", itemDtos);

        Map<String, Object> result = new HashMap<>();
        result.put("order", orderDto);

        return result;
    }

    @Override
    @Transactional
    public Long createOrderFromCart() {
        List<Item> cartItems = itemRepository.findByCountGreaterThan(0);

        if (cartItems.isEmpty()) {
            throw new IllegalStateException("Корзина пуста");
        }

        Order order = new Order();

        for (Item item : cartItems) {
            OrderItem orderItem = new OrderItem();
            orderItem.setItem(item);
            orderItem.setPrice(item.getPrice());
            orderItem.setCount(item.getCount());
            order.addItem(orderItem);

            item.setCount(0);
        }

        orderRepository.save(order);

        itemRepository.saveAll(cartItems);

        return order.getId();
    }
}
