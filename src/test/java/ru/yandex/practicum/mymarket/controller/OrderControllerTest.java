package ru.yandex.practicum.mymarket.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.yandex.practicum.mymarket.service.OrderService;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(OrderController.class)
@DisplayName("Тесты слоя контроллеров OrderController")
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderService orderService;

    @Test
    @DisplayName("GET /orders должен возвращать список заказов")
    void shouldReturnOrdersPage() throws Exception {
        when(orderService.getAllOrders()).thenReturn(Map.of("orders", List.of()));

        mockMvc.perform(get("/orders"))
                .andExpect(status().isOk())
                .andExpect(view().name("orders"))
                .andExpect(model().attributeExists("orders"));
    }

    @Test
    @DisplayName("GET /orders/{id} должен возвращать страницу заказа")
    void shouldReturnOrderPage() throws Exception {
        when(orderService.getOrderById(5L)).thenReturn(Map.of("order", Map.of("id", 5L)));

        mockMvc.perform(get("/orders/5"))
                .andExpect(status().isOk())
                .andExpect(view().name("order"))
                .andExpect(model().attributeExists("order"))
                .andExpect(model().attribute("newOrder", false));
    }

    @Test
    @DisplayName("GET /orders/{id}?newOrder=true должен показывать флаг нового заказа")
    void shouldReturnOrderPageWithNewOrderFlag() throws Exception {
        when(orderService.getOrderById(5L)).thenReturn(Map.of("order", Map.of("id", 5L)));

        mockMvc.perform(get("/orders/5").param("newOrder", "true"))
                .andExpect(status().isOk())
                .andExpect(view().name("order"))
                .andExpect(model().attribute("newOrder", true));
    }

    @Test
    @DisplayName("POST /buy должен создавать заказ и редиректить на страницу заказа")
    void shouldBuyAndRedirectToOrder() throws Exception {
        when(orderService.createOrderFromCart()).thenReturn(7L);

        mockMvc.perform(post("/buy"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders/7?newOrder=true"));

        verify(orderService).createOrderFromCart();
    }
}
