package ru.yandex.practicum.mymarket.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ru.yandex.practicum.mymarket.dto.Paging;
import ru.yandex.practicum.mymarket.entity.Item;
import ru.yandex.practicum.mymarket.repository.ItemRepository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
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
        Item item = item(1L, "Тестовый товар");
        PageImpl<Item> page = new PageImpl<>(List.of(item));

        when(itemRepository.findAll(any(Pageable.class))).thenReturn(page);

        Map<String, Object> result = itemService.getItemsPage(null, null, null, null);

        assertThat(result).containsKey("items");
        assertThat(result).containsKey("paging");
        assertThat(result.get("search")).isEqualTo("");
        assertThat(result.get("sort")).isEqualTo("NO");

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(itemRepository).findAll(pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getPageNumber()).isZero();
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(5);
        assertThat(pageableCaptor.getValue().getSort().isUnsorted()).isTrue();
    }

    @Test
    @DisplayName("Должен группировать товары по 3 и добавлять заглушки в последнюю строку")
    @SuppressWarnings("unchecked")
    void shouldGroupItemsByThreeWithStubs() {
        List<Item> items = List.of(
                item(1L, "A"), item(2L, "B"), item(3L, "C"), item(4L, "D")
        );
        when(itemRepository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(items, PageRequest.of(0, 5), 4));

        Map<String, Object> result = itemService.getItemsPage(null, null, 1, 5);

        List<List<Item>> rows = (List<List<Item>>) result.get("items");
        assertThat(rows).hasSize(2);
        assertThat(rows.get(0)).extracting(Item::getTitle).containsExactly("A", "B", "C");
        assertThat(rows.get(1)).hasSize(3);
        assertThat(rows.get(1).get(0).getTitle()).isEqualTo("D");
        assertThat(rows.get(1).get(1).getId()).isEqualTo(-1L);
        assertThat(rows.get(1).get(2).getId()).isEqualTo(-1L);
    }

    @Test
    @DisplayName("Должен искать по названию/описанию, сортировать по алфавиту и считать пагинацию")
    void shouldSearchSortAndPaginate() {
        Item item = item(1L, "Мяч");
        when(itemRepository.findByTitleContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
                eq("мяч"), eq("мяч"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(item), PageRequest.of(1, 10), 25));

        Map<String, Object> result = itemService.getItemsPage(" мяч ", "ALPHA", 2, 10);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(itemRepository).findByTitleContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
                eq("мяч"), eq("мяч"), pageableCaptor.capture());

        Pageable pageable = pageableCaptor.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(1);
        assertThat(pageable.getPageSize()).isEqualTo(10);
        assertThat(pageable.getSort().getOrderFor("title")).isNotNull();
        assertThat(pageable.getSort().getOrderFor("title").getDirection()).isEqualTo(Sort.Direction.ASC);

        Paging paging = (Paging) result.get("paging");
        assertThat(paging.pageNumber()).isEqualTo(2);
        assertThat(paging.pageSize()).isEqualTo(10);
        assertThat(paging.hasPrevious()).isTrue();
        assertThat(paging.hasNext()).isTrue();
        assertThat(result.get("sort")).isEqualTo("ALPHA");
    }

    @Test
    @DisplayName("Должен сортировать по цене по возрастанию")
    void shouldSortByPrice() {
        when(itemRepository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(item(1L, "Мяч"))));

        itemService.getItemsPage(null, "PRICE", 1, 5);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(itemRepository).findAll(pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getSort().getOrderFor("price")).isNotNull();
        assertThat(pageableCaptor.getValue().getSort().getOrderFor("price").getDirection())
                .isEqualTo(Sort.Direction.ASC);
    }

    @Test
    @DisplayName("Должен изменять количество товара действиями PLUS, MINUS и DELETE")
    void shouldUpdateItemCountByActions() {
        Item item = item(1L, "Мяч");
        item.setCount(1);
        when(itemRepository.findById(1L)).thenReturn(Optional.of(item));

        itemService.updateItemCount(1L, "PLUS");
        assertThat(item.getCount()).isEqualTo(2);

        itemService.updateItemCount(1L, "MINUS");
        assertThat(item.getCount()).isEqualTo(1);

        itemService.updateItemCount(1L, "DELETE");
        assertThat(item.getCount()).isZero();

        itemService.updateItemCount(1L, "MINUS");
        assertThat(item.getCount()).isZero();

        verify(itemRepository, times(4)).save(item);
    }

    @Test
    @DisplayName("Должен выбрасывать ошибку при неизвестном действии")
    void shouldRejectUnknownAction() {
        Item item = item(1L, "Мяч");
        when(itemRepository.findById(1L)).thenReturn(Optional.of(item));

        assertThatThrownBy(() -> itemService.updateItemCount(1L, "UNKNOWN"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Неизвестное действие");
    }

    @Test
    @DisplayName("Должен выбрасывать ошибку, если товар не найден")
    void shouldThrowWhenItemNotFound() {
        when(itemRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> itemService.updateItemCount(99L, "PLUS"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("99");

        assertThatThrownBy(() -> itemService.getItemById(99L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("Должен возвращать товар по идентификатору")
    void shouldReturnItemById() {
        Item item = item(1L, "Мяч");
        when(itemRepository.findById(1L)).thenReturn(Optional.of(item));

        assertThat(itemService.getItemById(1L)).isSameAs(item);
    }

    @Test
    @DisplayName("Должен собирать корзину и считать её итоговую стоимость")
    void shouldReturnCartItemsAndTotal() {
        Item first = item(1L, "Мяч");
        first.setPrice(100);
        first.setCount(2);

        Item second = item(2L, "Кружка");
        second.setPrice(50);
        second.setCount(3);

        when(itemRepository.findByCountGreaterThan(0)).thenReturn(List.of(first, second));

        Map<String, Object> result = itemService.getCartItems();

        assertThat((List<?>) result.get("items")).hasSize(2);
        assertThat(result.get("total")).isEqualTo(350L);
    }

    private Item item(long id, String title) {
        Item item = new Item();
        item.setId(id);
        item.setTitle(title);
        item.setDescription("Описание " + title);
        item.setImgPath("images/ball.svg");
        item.setPrice(100);
        return item;
    }
}
