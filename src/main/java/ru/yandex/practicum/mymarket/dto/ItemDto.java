package ru.yandex.practicum.mymarket.dto;

public record ItemDto(
        long id,
        String title,
        long price,
        int count
) {}
