package ru.yandex.practicum.mymarket.service;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ru.yandex.practicum.mymarket.entity.Item;
import ru.yandex.practicum.mymarket.repository.ItemRepository;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest
@DisplayName("Тесты слоя сервисов ItemService")
class ItemServiceImplTest {

    @Autowired
    private ItemService itemService;

    @MockitoBean
    private ItemRepository itemRepository;

    @Test
    @DisplayName("Должен возвращать страницу товаров с дефолтными параметрами, если они не переданы")
    void shouldReturnItemsPageWithDefaultParams() {
        // Arrange
        Item item = new Item();
        item.setId(1L);
        item.setTitle("Тестовый товар");
        Page<Item> page = new PageImpl<>(List.of(item));

        // Настройка мока
        when(itemRepository.findAll(any(PageRequest.class))).thenReturn(page);

        // Act
        Map<String, Object> result = itemService.getItemsPage(null, null, null, null);

        // Assert
        assertThat(result).containsKey("items");
        assertThat(result).containsKey("paging");
        assertThat(result.get("search")).isEqualTo("");
        assertThat(result.get("sort")).isEqualTo("NO");
    }
}
