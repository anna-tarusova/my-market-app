package ru.yandex.practicum.mymarket.service;

import java.io.InputStream;

public interface ItemImportService {

    /**
     * Импортирует товары из CSV-потока.
     * Формат строки: title,description,imgPath,price[,count].
     * Первая строка может быть заголовком.
     *
     * @return количество сохранённых товаров
     */
    int importFromCsv(InputStream inputStream);
}
