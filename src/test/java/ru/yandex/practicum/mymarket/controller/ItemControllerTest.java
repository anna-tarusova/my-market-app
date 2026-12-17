package ru.yandex.practicum.mymarket.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.yandex.practicum.mymarket.dto.Paging;
import ru.yandex.practicum.mymarket.entity.Item;
import ru.yandex.practicum.mymarket.service.ItemImportException;
import ru.yandex.practicum.mymarket.service.ItemImportService;
import ru.yandex.practicum.mymarket.service.ItemService;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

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
        when(itemService.getItemsPage(any(), any(), any(), any())).thenReturn(mockItemsPage());

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("items"))
                .andExpect(model().attributeExists("items"))
                .andExpect(model().attributeExists("paging"));
    }

    @Test
    @DisplayName("GET /items должен возвращать тот же шаблон витрины")
    void shouldReturnItemsTemplateForItemsPath() throws Exception {
        when(itemService.getItemsPage(any(), any(), any(), any())).thenReturn(mockItemsPage());

        mockMvc.perform(get("/items"))
                .andExpect(status().isOk())
                .andExpect(view().name("items"))
                .andExpect(model().attributeExists("items"))
                .andExpect(model().attributeExists("paging"));
    }

    @Test
    @DisplayName("GET /items/{id} должен возвращать карточку товара")
    void shouldReturnItemPage() throws Exception {
        Item item = item(1L, "Мяч");
        when(itemService.getItemById(1L)).thenReturn(item);

        mockMvc.perform(get("/items/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("item"))
                .andExpect(model().attribute("item", item));
    }

    @Test
    @DisplayName("POST /items должен обновлять количество и сохранять параметры фильтрации в редиректе")
    void shouldUpdateItemCountAndRedirectWithFilters() throws Exception {
        mockMvc.perform(post("/items")
                        .param("id", "1")
                        .param("action", "PLUS")
                        .param("search", "ball")
                        .param("sort", "PRICE")
                        .param("pageNumber", "2")
                        .param("pageSize", "10"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/items?search=ball&sort=PRICE&pageNumber=2&pageSize=10"));

        verify(itemService).updateItemCount(1L, "PLUS");
    }

    @Test
    @DisplayName("POST /items/{id} должен обновлять количество и возвращать карточку товара")
    void shouldUpdateItemCountFromItemPage() throws Exception {
        Item item = item(1L, "Мяч");
        item.setCount(1);
        when(itemService.getItemById(1L)).thenReturn(item);

        mockMvc.perform(post("/items/1").param("action", "PLUS"))
                .andExpect(status().isOk())
                .andExpect(view().name("item"))
                .andExpect(model().attribute("item", item));

        verify(itemService).updateItemCount(1L, "PLUS");
    }

    @Test
    @DisplayName("GET /cart/items должен возвращать корзину с товарами и итогом")
    void shouldReturnCart() throws Exception {
        Map<String, Object> cart = new HashMap<>();
        cart.put("items", List.of(item(1L, "Мяч")));
        cart.put("total", 350L);
        when(itemService.getCartItems()).thenReturn(cart);

        mockMvc.perform(get("/cart/items"))
                .andExpect(status().isOk())
                .andExpect(view().name("cart"))
                .andExpect(model().attributeExists("items"))
                .andExpect(model().attribute("total", 350L));
    }

    @Test
    @DisplayName("POST /cart/items должен обновлять корзину и возвращать её шаблон")
    void shouldUpdateCartItem() throws Exception {
        Map<String, Object> cart = new HashMap<>();
        cart.put("items", List.of());
        cart.put("total", 0L);
        when(itemService.getCartItems()).thenReturn(cart);

        mockMvc.perform(post("/cart/items")
                        .param("id", "1")
                        .param("action", "DELETE"))
                .andExpect(status().isOk())
                .andExpect(view().name("cart"))
                .andExpect(model().attributeExists("items"))
                .andExpect(model().attribute("total", 0L));

        verify(itemService).updateItemCount(1L, "DELETE");
    }

    @Test
    @DisplayName("POST /items/import должен импортировать CSV и показывать сообщение")
    void shouldImportCsvFile() throws Exception {
        when(itemImportService.importFromCsv(any(InputStream.class))).thenReturn(3);
        MockMultipartFile file = new MockMultipartFile(
                "file", "items.csv", "text/csv",
                "title,description,imgPath,price\n".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/items/import").file(file))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/items"))
                .andExpect(flash().attribute("importMessage", "Импортировано товаров: 3"));

        verify(itemImportService).importFromCsv(any(InputStream.class));
    }

    @Test
    @DisplayName("POST /items/import должен сообщать об ошибке при пустом файле")
    void shouldReportErrorWhenImportFileIsEmpty() throws Exception {
        MockMultipartFile empty = new MockMultipartFile(
                "file", "items.csv", "text/csv", new byte[0]);

        mockMvc.perform(multipart("/items/import").file(empty))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/items"))
                .andExpect(flash().attribute("importError", "Выберите CSV-файл с товарами"));

        verifyNoInteractions(itemImportService);
    }

    @Test
    @DisplayName("POST /items/import должен показывать ошибку парсинга из сервиса импорта")
    void shouldReportImportServiceError() throws Exception {
        when(itemImportService.importFromCsv(any(InputStream.class)))
                .thenThrow(new ItemImportException("Строка 2: некорректное значение поля «цена»"));
        MockMultipartFile file = new MockMultipartFile(
                "file", "items.csv", "text/csv",
                "title,description,imgPath,price\nbad,row\n".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/items/import").file(file))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/items"))
                .andExpect(flash().attribute("importError",
                        "Строка 2: некорректное значение поля «цена»"));
    }

    private Map<String, Object> mockItemsPage() {
        Map<String, Object> mockResult = new HashMap<>();
        mockResult.put("items", List.of());
        mockResult.put("search", "");
        mockResult.put("sort", "NO");
        mockResult.put("paging", new Paging(5, 1, false, false));
        return mockResult;
    }

    private Item item(long id, String title) {
        Item item = new Item();
        item.setId(id);
        item.setTitle(title);
        item.setDescription("Описание");
        item.setImgPath("images/ball.svg");
        item.setPrice(100);
        return item;
    }
}
