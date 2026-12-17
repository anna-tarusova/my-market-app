package ru.yandex.practicum.mymarket.repository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import ru.yandex.practicum.mymarket.entity.Item;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@DisplayName("Тесты слоя репозитория ItemRepository")
class ItemRepositoryTest {

    @Autowired
    private ItemRepository itemRepository;

    @Test
    @DisplayName("Должен находить товары по части названия или описания, игнорируя регистр")
    void shouldFindItemsByTitleOrDescriptionIgnoreCase() {
        // Arrange
        Item item1 = new Item();
        item1.setTitle("Красный Мяч");
        item1.setDescription("Игрушка для собак");
        itemRepository.save(item1);

        Item item2 = new Item();
        item2.setTitle("Синий Кубик");
        item2.setDescription("Развивающая игрушка");
        itemRepository.save(item2);

        // Act
        Page<Item> result = itemRepository.findByTitleContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
                "игруш", "игруш", PageRequest.of(0, 10)
        );

        // Assert
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getContent()).extracting(Item::getTitle)
                .containsExactlyInAnyOrder("Красный Мяч", "Синий Кубик");
    }
}
