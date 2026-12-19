package ru.yandex.practicum.mymarket.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.mymarket.entity.Item;
import ru.yandex.practicum.mymarket.repository.ItemRepository;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class ItemImportServiceImpl implements ItemImportService {

    private static final List<String> HEADER_FIELDS =
            List.of("title", "description", "imgpath", "price", "count");

    private final ItemRepository itemRepository;

    public ItemImportServiceImpl(ItemRepository itemRepository) {
        this.itemRepository = itemRepository;
    }

    @Override
    @Transactional
    public int importFromCsv(InputStream inputStream) {
        List<Item> items = parseItems(inputStream);
        if (items.isEmpty()) {
            throw new ItemImportException("Файл не содержит товаров");
        }
        itemRepository.saveAll(items);
        return items.size();
    }

    private List<Item> parseItems(InputStream inputStream) {
        List<Item> items = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            int lineNumber = 0;
            boolean firstLine = true;
            boolean headerChecked = false;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (firstLine) {
                    line = stripBom(line);
                    firstLine = false;
                }
                if (line.trim().isEmpty()) {
                    continue;
                }

                List<String> fields = parseCsvLine(line, lineNumber);
                if (!headerChecked) {
                    headerChecked = true;
                    if (isHeader(fields)) {
                        continue;
                    }
                }
                items.add(toItem(fields, lineNumber));
            }
        } catch (IOException e) {
            throw new ItemImportException("Не удалось прочитать файл: " + e.getMessage());
        }
        return items;
    }

    private String stripBom(String line) {
        return line.startsWith("\uFEFF") ? line.substring(1) : line;
    }

    private boolean isHeader(List<String> fields) {
        if (fields.size() < 4 || fields.size() > HEADER_FIELDS.size()) {
            return false;
        }
        for (int i = 0; i < fields.size(); i++) {
            if (!HEADER_FIELDS.get(i).equalsIgnoreCase(fields.get(i))) {
                return false;
            }
        }
        return true;
    }

    private Item toItem(List<String> fields, int lineNumber) {
        if (fields.size() < 4) {
            throw new ItemImportException(
                    "Строка " + lineNumber + ": ожидается не менее 4 полей (title,description,imgPath,price)");
        }

        String title = fields.get(0);
        String description = fields.get(1);
        String imgPath = fields.get(2);

        if (title.isBlank()) {
            throw new ItemImportException("Строка " + lineNumber + ": не указано название товара");
        }
        if (imgPath.isBlank()) {
            throw new ItemImportException("Строка " + lineNumber + ": не указан путь к изображению");
        }

        long price = parseLong(fields.get(3), lineNumber, "цена");
        if (price < 0) {
            throw new ItemImportException("Строка " + lineNumber + ": цена не может быть отрицательной");
        }

        int count = 0;
        if (fields.size() >= 5 && !fields.get(4).isBlank()) {
            count = parseInt(fields.get(4), lineNumber, "количество");
            if (count < 0) {
                throw new ItemImportException("Строка " + lineNumber + ": количество не может быть отрицательным");
            }
        }

        Item item = new Item();
        item.setTitle(title);
        item.setDescription(description);
        item.setImgPath(imgPath);
        item.setPrice(price);
        item.setCount(count);
        return item;
    }

    private long parseLong(String value, int lineNumber, String fieldName) {
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            throw new ItemImportException(
                    "Строка " + lineNumber + ": некорректное значение поля «" + fieldName + "»: " + value);
        }
    }

    private int parseInt(String value, int lineNumber, String fieldName) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new ItemImportException(
                    "Строка " + lineNumber + ": некорректное значение поля «" + fieldName + "»: " + value);
        }
    }

    private List<String> parseCsvLine(String line, int lineNumber) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }

        if (inQuotes) {
            throw new ItemImportException("Строка " + lineNumber + ": незакрытая кавычка");
        }

        fields.add(current.toString().trim());
        return fields;
    }
}
