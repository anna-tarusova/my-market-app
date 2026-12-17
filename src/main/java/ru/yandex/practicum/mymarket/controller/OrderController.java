package ru.yandex.practicum.mymarket.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import ru.yandex.practicum.mymarket.service.OrderService;

import java.util.Map;

@Controller
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/orders")
    public String getAllOrders(Model model) {
        Map<String, Object> result = orderService.getAllOrders();
        model.addAttribute("orders", result.get("orders"));
        return "orders";
    }

    @PostMapping("/buy")
    public String buy() {
        Long orderId = orderService.createOrderFromCart();
        return "redirect:/orders/" + orderId + "?newOrder=true";
    }

    @GetMapping("/orders/{id}")
    public String getOrderById(
            @PathVariable Long id,
            @RequestParam(required = false, defaultValue = "false") Boolean newOrder,
            Model model
    ) {
        Map<String, Object> result = orderService.getOrderById(id);

        model.addAttribute("order", result.get("order"));
        model.addAttribute("newOrder", newOrder);

        return "order";
    }
}
