package ru.yandex.practicum.mymarket.service;

/**
 * Ошибка импорта списка товаров (например, некорректный CSV-файл).
 */
public class ItemImportException extends RuntimeException {

    public ItemImportException(String message) {
        super(message);
    }
}
