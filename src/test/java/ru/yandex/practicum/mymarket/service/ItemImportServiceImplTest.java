package ru.yandex.practicum.mymarket.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.yandex.practicum.mymarket.entity.Item;
import ru.yandex.practicum.mymarket.repository.ItemRepository;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
@DisplayName("Тесты импорта товаров из CSV")
class ItemImportServiceImplTest {

    @Mock
    private ItemRepository itemRepository;

    @InjectMocks
    private ItemImportServiceImpl importService;

    @Test
    @DisplayName("Должен импортировать товары из CSV с заголовком, кавычками и необязательным количеством")
    @SuppressWarnings("unchecked")
    void shouldImportItemsWithHeaderQuotesAndOptionalCount() {
        String csv = "\uFEFFtitle,description,imgPath,price,count\r\n"
                + "\"Плед, флисовый\",\"Мягкий \"\"плед\"\", 150×200 см\",images/backpack.svg,1490,2\r\n"
                + "\r\n"
                + "Термос,Термос 500 мл,images/mug.svg,1290\r\n";

        int imported = importService.importFromCsv(stream(csv));

        assertThat(imported).isEqualTo(2);
        ArgumentCaptor<List<Item>> captor = ArgumentCaptor.forClass(List.class);
        verify(itemRepository).saveAll(captor.capture());
        List<Item> items = captor.getValue();

        assertThat(items).hasSize(2);
        Item first = items.get(0);
        assertThat(first.getTitle()).isEqualTo("Плед, флисовый");
        assertThat(first.getDescription()).isEqualTo("Мягкий \"плед\", 150×200 см");
        assertThat(first.getImgPath()).isEqualTo("images/backpack.svg");
        assertThat(first.getPrice()).isEqualTo(1490L);
        assertThat(first.getCount()).isEqualTo(2);

        Item second = items.get(1);
        assertThat(second.getTitle()).isEqualTo("Термос");
        assertThat(second.getPrice()).isEqualTo(1290L);
        assertThat(second.getCount()).isZero();
    }

    @Test
    @DisplayName("Должен импортировать CSV без заголовка, даже если название товара — title")
    @SuppressWarnings("unchecked")
    void shouldImportItemsWithoutHeader() {
        String csv = "title,Описание,images/ball.svg,100\n";

        int imported = importService.importFromCsv(stream(csv));

        assertThat(imported).isEqualTo(1);
        ArgumentCaptor<List<Item>> captor = ArgumentCaptor.forClass(List.class);
        verify(itemRepository).saveAll(captor.capture());

        List<Item> items = captor.getValue();
        assertThat(items).hasSize(1);
        assertThat(items.get(0).getTitle()).isEqualTo("title");
    }

    @Test
    @DisplayName("Должен распознавать заголовок только при совпадении всех колонок")
    @SuppressWarnings("unchecked")
    void shouldRecognizeHeaderOnlyByFullColumnMatch() {
        String csv = "TITLE,DESCRIPTION,IMGPATH,PRICE,COUNT\n"
                + "Товар,Описание,images/ball.svg,100,0\n";

        int imported = importService.importFromCsv(stream(csv));

        assertThat(imported).isEqualTo(1);
        ArgumentCaptor<List<Item>> captor = ArgumentCaptor.forClass(List.class);
        verify(itemRepository).saveAll(captor.capture());

        List<Item> items = captor.getValue();
        assertThat(items).hasSize(1);
        assertThat(items.get(0).getTitle()).isEqualTo("Товар");
    }

    @Test
    @DisplayName("Должен отклонять строку с недостаточным количеством полей")
    void shouldRejectRowWithTooFewFields() {
        assertThatThrownBy(() -> importService.importFromCsv(stream("Товар,Описание,images/ball.svg\n")))
                .isInstanceOf(ItemImportException.class)
                .hasMessageContaining("Строка 1")
                .hasMessageContaining("не менее 4 полей");

        verifyNoInteractions(itemRepository);
    }

    @Test
    @DisplayName("Должен сообщать номер строки при некорректной цене и не сохранять товары")
    void shouldRejectInvalidPriceWithLineNumber() {
        String csv = "title,description,imgPath,price\n"
                + "Товар,Описание,images/ball.svg,abc\n";

        assertThatThrownBy(() -> importService.importFromCsv(stream(csv)))
                .isInstanceOf(ItemImportException.class)
                .hasMessageContaining("Строка 2")
                .hasMessageContaining("цена");

        verifyNoInteractions(itemRepository);
    }

    @Test
    @DisplayName("Должен отклонять отрицательную цену и пустое название")
    void shouldRejectNegativePriceAndBlankTitle() {
        assertThatThrownBy(() -> importService.importFromCsv(
                stream("Товар,Описание,images/ball.svg,-10\n")))
                .isInstanceOf(ItemImportException.class)
                .hasMessageContaining("цена не может быть отрицательной");

        assertThatThrownBy(() -> importService.importFromCsv(
                stream(",Описание,images/ball.svg,100\n")))
                .isInstanceOf(ItemImportException.class)
                .hasMessageContaining("название");

        verifyNoInteractions(itemRepository);
    }

    @Test
    @DisplayName("Должен отклонять пустой файл и незакрытую кавычку")
    void shouldRejectEmptyFileAndUnterminatedQuote() {
        assertThatThrownBy(() -> importService.importFromCsv(stream("")))
                .isInstanceOf(ItemImportException.class)
                .hasMessageContaining("не содержит товаров");

        assertThatThrownBy(() -> importService.importFromCsv(
                stream("\"Товар,Описание,images/ball.svg,100\n")))
                .isInstanceOf(ItemImportException.class)
                .hasMessageContaining("незакрытая кавычка");

        verifyNoInteractions(itemRepository);
    }

    @Test
    @DisplayName("Не должен сохранять частично разобранные товары при ошибке")
    void shouldNotSaveAnythingOnError() {
        String csv = "Товар 1,Описание,images/ball.svg,100\n"
                + "Товар 2,Описание,images/ball.svg,не число\n";

        assertThatThrownBy(() -> importService.importFromCsv(stream(csv)))
                .isInstanceOf(ItemImportException.class)
                .hasMessageContaining("Строка 2");

        verify(itemRepository, org.mockito.Mockito.never()).saveAll(anyList());
    }

    private ByteArrayInputStream stream(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }
}
