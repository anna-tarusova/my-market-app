package ru.yandex.practicum.mymarket.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.yandex.practicum.mymarket.dto.Paging;
import ru.yandex.practicum.mymarket.service.ItemImportService;
import ru.yandex.practicum.mymarket.service.ItemService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ItemController.class)
@DisplayName("Тесты слоя контроллеров ItemController")
class ItemControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ItemService itemService;

    @MockitoBean
    private ItemImportService itemImportService;

    @Test
    @DisplayName("GET / должен вызывать сервис и возвращать шаблон 'items'")
    void shouldReturnItemsTemplate() throws Exception {
        // Arrange
        Map<String, Object> mockResult = new HashMap<>();
        mockResult.put("items", List.of()); // пустой список списков
        mockResult.put("search", "");
        mockResult.put("sort", "NO");

        Paging mockPaging = new Paging(5,
                1, false, false);
        mockResult.put("paging", mockPaging);

        when(itemService.getItemsPage(any(), any(), any(), any())).thenReturn(mockResult);

        // Act & Assert
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("items"))
                .andExpect(model().attributeExists("items"))
                .andExpect(model().attributeExists("paging"));
    }
}
