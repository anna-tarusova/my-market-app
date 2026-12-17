package ru.yandex.practicum.mymarket;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.mymarket.entity.Item;
import ru.yandex.practicum.mymarket.repository.ItemRepository;
import ru.yandex.practicum.mymarket.repository.OrderRepository;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@DisplayName("Интеграционный тест сценария покупки и импорта товаров")
class ShopFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Test
    @DisplayName("Должен отрисовать витрину с товарами из data.sql")
    void shouldRenderStorefrontWithSeedItems() throws Exception {
        mockMvc.perform(get("/").param("pageSize", "2"))
                .andExpect(status().isOk())
                .andExpect(view().name("items"))
                .andExpect(content().string(containsString("Витрина магазина")))
                .andExpect(content().string(containsString("Импорт товаров")))
                .andExpect(content().string(containsString("Мяч футбольный")));
    }

    @Test
    @DisplayName("Должен добавлять товар в корзину, оформлять заказ и показывать страницу заказа")
    void shouldAddToCartBuyAndShowOrder() throws Exception {
        Item item = itemRepository.findAll().get(0);
        item.setCount(0);
        itemRepository.save(item);
        long initialOrders = orderRepository.count();

        mockMvc.perform(post("/items")
                        .param("id", String.valueOf(item.getId()))
                        .param("action", "PLUS"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/items"));

        mockMvc.perform(get("/cart/items"))
                .andExpect(status().isOk())
                .andExpect(view().name("cart"))
                .andExpect(content().string(containsString(item.getTitle())))
                .andExpect(content().string(containsString("Итого: " + item.getPrice() + " руб.")));

        MvcResult buyResult = mockMvc.perform(post("/buy"))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        String redirectUrl = buyResult.getResponse().getRedirectedUrl();
        assertThat(redirectUrl).isNotNull();
        assertThat(redirectUrl).startsWith("/orders/").endsWith("?newOrder=true");

        String orderUrl = redirectUrl.substring(0, redirectUrl.indexOf('?'));
        mockMvc.perform(get(orderUrl).param("newOrder", "true"))
                .andExpect(status().isOk())
                .andExpect(view().name("order"))
                .andExpect(content().string(containsString("Успешная покупка")))
                .andExpect(content().string(containsString(item.getTitle())))
                .andExpect(content().string(containsString("Сумма: " + item.getPrice() + " руб.")));

        assertThat(itemRepository.findById(item.getId()).orElseThrow().getCount()).isZero();
        assertThat(orderRepository.count()).isEqualTo(initialOrders + 1);

        mockMvc.perform(get("/orders"))
                .andExpect(status().isOk())
                .andExpect(view().name("orders"))
                .andExpect(content().string(containsString("Заказ №")));
    }

    @Test
    @DisplayName("Должен импортировать товары из загруженного CSV-файла")
    void shouldImportItemsFromCsv() throws Exception {
        String csv = "title,description,imgPath,price,count\n"
                + "Интеграционный товар,Описание товара,images/ball.svg,123,0\n";
        MockMultipartFile file = new MockMultipartFile(
                "file", "items.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/items/import").file(file))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/items"))
                .andExpect(flash().attribute("importMessage", "Импортировано товаров: 1"));

        assertThat(itemRepository.findAll())
                .extracting(Item::getTitle)
                .contains("Интеграционный товар");
    }
}
