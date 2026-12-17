package ru.yandex.practicum.mymarket.entity;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "items")
public class Item {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    private String title;
    private String description;
    private String imgPath;
    private long price;

    // Поле count: если это просто хранимое значение, оставляем так.
    // Если оно вычисляется из корзины, позже добавим @Transient
    private int count;
}