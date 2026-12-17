package ru.yandex.practicum.mymarket.controller;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import ru.yandex.practicum.mymarket.entity.Item;
import ru.yandex.practicum.mymarket.service.ItemService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

@Controller
public class ItemController {

    private final ItemService itemService;

    public ItemController(ItemService itemService) {
        this.itemService = itemService;
    }

    @GetMapping({"/", "/items"})
    public String getItems(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) Integer pageNumber,
            @RequestParam(required = false) Integer pageSize,
            Model model
    ) {
        Map<String, Object> result = itemService.getItemsPage(search, sort, pageNumber, pageSize);

        // Добавление атрибутов в модель для Thymeleaf
        model.addAttribute("items", result.get("items"));
        model.addAttribute("search", result.get("search"));
        model.addAttribute("sort", result.get("sort"));
        model.addAttribute("paging", result.get("paging"));

        // Возвращение имени шаблона (items.html)
        return "items";
    }

    @PostMapping("/items")
    public String updateItemCount(
            @RequestParam Long id,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) Integer pageNumber,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam String action
    ) {
        itemService.updateItemCount(id, action);

        StringBuilder redirectUrl = new StringBuilder("redirect:/items?");

        if (search != null && !search.isEmpty()) {
            redirectUrl.append("search=").append(search).append("&");
        }
        if (sort != null && !sort.isEmpty()) {
            redirectUrl.append("sort=").append(sort).append("&");
        }
        if (pageNumber != null) {
            redirectUrl.append("pageNumber=").append(pageNumber).append("&");
        }
        if (pageSize != null) {
            redirectUrl.append("pageSize=").append(pageSize).append("&");
        }

        // Убираем последний '&' если он есть
        String url = redirectUrl.toString();
        if (url.endsWith("&")) {
            url = url.substring(0, url.length() - 1);
        }
        if (url.endsWith("?")) {
            url = url.substring(0, url.length() - 1);
        }

        return url;
    }

    @GetMapping("/items/{id}")
    public String getItemById(@PathVariable Long id, Model model) {
        Item item = itemService.getItemById(id);
        model.addAttribute("item", item);
        return "item";
    }

    @PostMapping("/items/{id}")
    public String updateItemCountFromItemPage(
            @PathVariable Long id,
            @RequestParam String action,
            Model model
    ) {
        itemService.updateItemCount(id, action);

        Item item = itemService.getItemById(id);

        model.addAttribute("item", item);

        return "item";
    }

    @GetMapping("/cart/items")
    public String getCartItems(Model model) {
        Map<String, Object> result = itemService.getCartItems();

        model.addAttribute("items", result.get("items"));
        model.addAttribute("total", result.get("total"));

        return "cart";
    }

    @PostMapping("/cart/items")
    public String updateCartItem(
            @RequestParam Long id,
            @RequestParam String action,
            Model model
    ) {
        itemService.updateItemCount(id, action);

        Map<String, Object> result = itemService.getCartItems();

        model.addAttribute("items", result.get("items"));
        model.addAttribute("total", result.get("total"));

        return "cart";
    }
}
