package ru.yandex.practicum.mymarket.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ru.yandex.practicum.mymarket.dto.ItemDto;
import ru.yandex.practicum.mymarket.entity.Item;
import ru.yandex.practicum.mymarket.entity.Order;
import ru.yandex.practicum.mymarket.entity.OrderItem;
import ru.yandex.practicum.mymarket.repository.ItemRepository;
import ru.yandex.practicum.mymarket.repository.OrderRepository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
@DisplayName("Тесты слоя сервисов OrderService")
class OrderServiceImplTest {

    @Autowired
    private OrderService orderService;

    @MockitoBean
    private OrderRepository orderRepository;

    @MockitoBean
    private ItemRepository itemRepository;

    @Test
    @DisplayName("Должен возвращать все заказы с товарами и суммой")
    @SuppressWarnings("unchecked")
    void shouldReturnAllOrdersWithItemsAndTotal() {
        Order order = orderWithItem(5L, 1L, "Мяч", 150, 2);
        when(orderRepository.findAll()).thenReturn(List.of(order));

        Map<String, Object> result = orderService.getAllOrders();

        List<Map<String, Object>> orders = (List<Map<String, Object>>) result.get("orders");
        assertThat(orders).hasSize(1);
        Map<String, Object> dto = orders.get(0);
        assertThat(dto).containsEntry("id", 5L);
        assertThat(dto).containsEntry("totalSum", 300L);
        List<ItemDto> items = (List<ItemDto>) dto.get("items");
        assertThat(items).containsExactly(new ItemDto(1L, "Мяч", 150L, 2));
    }

    @Test
    @DisplayName("Должен возвращать заказ по идентификатору")
    @SuppressWarnings("unchecked")
    void shouldReturnOrderById() {
        Order order = orderWithItem(5L, 1L, "Мяч", 150, 2);
        when(orderRepository.findById(5L)).thenReturn(Optional.of(order));

        Map<String, Object> result = orderService.getOrderById(5L);

        Map<String, Object> dto = (Map<String, Object>) result.get("order");
        assertThat(dto).containsEntry("id", 5L);
        assertThat(dto).containsEntry("totalSum", 300L);
        assertThat((List<ItemDto>) dto.get("items"))
                .containsExactly(new ItemDto(1L, "Мяч", 150L, 2));
    }

    @Test
    @DisplayName("Должен выбрасывать ошибку, если заказ не найден")
    void shouldThrowWhenOrderNotFound() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.getOrderById(99L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("Должен создавать заказ из корзины и обнулять количество товаров")
    void shouldCreateOrderFromCart() {
        Item first = item(1L, "Мяч", 100, 2);
        Item second = item(2L, "Кружка", 50, 3);
        when(itemRepository.findByCountGreaterThan(0)).thenReturn(List.of(first, second));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setId(42L);
            return order;
        });

        Long orderId = orderService.createOrderFromCart();

        assertThat(orderId).isEqualTo(42L);
        assertThat(first.getCount()).isZero();
        assertThat(second.getCount()).isZero();
        verify(itemRepository).saveAll(List.of(first, second));

        ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(orderCaptor.capture());
        Order saved = orderCaptor.getValue();
        assertThat(saved.getItems()).hasSize(2);
        assertThat(saved.getTotalSum()).isEqualTo(350L);
        assertThat(saved.getItems())
                .extracting(OrderItem::getPrice, OrderItem::getCount)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple(100L, 2),
                        org.assertj.core.groups.Tuple.tuple(50L, 3)
                );
    }

    @Test
    @DisplayName("Должен выбрасывать ошибку при попытке оформить пустую корзину")
    void shouldThrowWhenCartIsEmpty() {
        when(itemRepository.findByCountGreaterThan(0)).thenReturn(List.of());

        assertThatThrownBy(() -> orderService.createOrderFromCart())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Корзина пуста");
        verify(orderRepository, never()).save(any());
    }

    private Item item(long id, String title, long price, int count) {
        Item item = new Item();
        item.setId(id);
        item.setTitle(title);
        item.setPrice(price);
        item.setCount(count);
        return item;
    }

    private Order orderWithItem(long orderId, long itemId, String title, long price, int count) {
        Order order = new Order();
        order.setId(orderId);

        OrderItem orderItem = new OrderItem();
        orderItem.setItem(item(itemId, title, price, 0));
        orderItem.setPrice(price);
        orderItem.setCount(count);
        order.addItem(orderItem);

        return order;
    }
}
