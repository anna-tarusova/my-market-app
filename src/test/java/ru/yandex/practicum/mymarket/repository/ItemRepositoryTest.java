package ru.yandex.practicum.mymarket.repository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import ru.yandex.practicum.mymarket.entity.Item;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@DisplayName("Тесты слоя репозитория ItemRepository")
class ItemRepositoryTest {

    @Autowired
    private ItemRepository itemRepository;

    @Test
    @DisplayName("Должен находить товары по части названия или описания, игнорируя регистр")
    void shouldFindItemsByTitleOrDescriptionIgnoreCase() {
        Item item1 = new Item();
        item1.setTitle("Красный Мяч");
        item1.setDescription("Игрушка для собак");
        itemRepository.save(item1);

        Item item2 = new Item();
        item2.setTitle("Синий Кубик");
        item2.setDescription("Развивающая игрушка");
        itemRepository.save(item2);

        Page<Item> result = itemRepository.findByTitleContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
                "игруш", "игруш", PageRequest.of(0, 10)
        );

        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getContent()).extracting(Item::getTitle)
                .containsExactlyInAnyOrder("Красный Мяч", "Синий Кубик");
    }

    @Test
    @DisplayName("Должен находить только товары с положительным количеством")
    void shouldFindItemsWithPositiveCount() {
        Item inCart = new Item();
        inCart.setTitle("В корзине");
        inCart.setDescription("Описание");
        inCart.setImgPath("images/ball.svg");
        inCart.setPrice(100);
        inCart.setCount(2);
        itemRepository.save(inCart);

        Item notInCart = new Item();
        notInCart.setTitle("Не в корзине");
        notInCart.setDescription("Описание");
        notInCart.setImgPath("images/ball.svg");
        notInCart.setPrice(100);
        notInCart.setCount(0);
        itemRepository.save(notInCart);

        List<Item> result = itemRepository.findByCountGreaterThan(0);

        assertThat(result).extracting(Item::getTitle).containsExactly("В корзине");
    }
}
