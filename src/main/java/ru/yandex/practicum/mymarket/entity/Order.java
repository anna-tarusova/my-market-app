package ru.yandex.practicum.mymarket.entity;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<OrderItem> items = new ArrayList<>();

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public List<OrderItem> getItems() { return items; }
    public void setItems(List<OrderItem> items) { this.items = items; }

    // Вспомогательный метод для добавления товара
    public void addItem(OrderItem item) {
        items.add(item);
        item.setOrder(this);
    }

    // Метод для расчета общей суммы
    public long getTotalSum() {
        return items.stream()
                .mapToLong(item -> item.getPrice() * item.getCount())
                .sum();
    }
}
