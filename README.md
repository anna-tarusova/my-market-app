# My Market App

Учебное веб-приложение «Витрина магазина» на Spring Boot: каталог товаров с поиском, сортировкой и пагинацией, корзина и история заказов. Серверный рендеринг страниц выполняется шаблонами Thymeleaf, данные хранятся в базе через Spring Data JPA.

## Стек

- **Java 21**
- **Spring Boot 3.4.1**
  - Spring MVC (`spring-boot-starter-web`)
  - Thymeleaf (`spring-boot-starter-thymeleaf`)
  - Spring Data JPA (`spring-boot-starter-data-jpa`)
  - Bean Validation (`spring-boot-starter-validation`)
- **H2** — встроенная база данных (runtime)
- **Lombok**
- **JUnit 5 + Mockito + AssertJ** — тесты
- **Maven** (Maven Wrapper в комплекте)

## Возможности

- Витрина товаров с карточками, сгруппированными по 3 в ряд.
- Поиск по названию и описанию без учёта регистра.
- Сортировка: без сортировки, по алфавиту, по цене.
- Пагинация с настраиваемым размером страницы (2–100).
- Карточка отдельного товара.
- Корзина: увеличение/уменьшение количества, удаление товара, подсчёт итоговой суммы.
- Оформление заказа из корзины с переходом на страницу созданного заказа.
- Список заказов и детальная страница заказа.
- Демонстрационные товары и изображения, загружаемые при старте приложения.
- Импорт товаров из CSV-файла через витрину.

## Структура проекта

```
my-market-app
├── Dockerfile
├── .dockerignore
├── samples/items.csv                         # пример CSV для импорта товаров
├── pom.xml
├── mvnw, mvnw.cmd
└── src
    ├── main
    │   ├── java/ru/yandex/practicum/mymarket
    │   │   ├── MyMarketAppApplication.java   # точка входа
    │   │   ├── controller                    # ItemController, OrderController
    │   │   ├── service                       # интерфейсы и реализации бизнес-логики
    │   │   ├── repository                    # Spring Data JPA репозитории
    │   │   ├── entity                        # Item, Order, OrderItem
    │   │   └── dto                           # ItemDto, Paging
    │   └── resources
    │       ├── application.properties
    │       ├── data.sql                      # начальные товары
    │       ├── static/images                 # изображения товаров (SVG)
    │       └── templates                     # items, item, cart, orders, order
    └── test/java/ru/yandex/practicum/mymarket
        ├── controller/ItemControllerTest.java
        ├── service/ItemServiceImplTest.java
        └── repository/ItemRepositoryTest.java
```

## Запуск

Требуется установленный **JDK 21**. Maven устанавливать не нужно — используется wrapper.

```bash
# macOS / Linux
./mvnw spring-boot:run

# Windows
mvnw.cmd spring-boot:run
```

После запуска приложение доступно по адресу: <http://localhost:8080>

Сборка и упаковка в исполняемый JAR:

```bash
./mvnw clean package
java -jar target/my-market-app-0.0.1-SNAPSHOT.jar
```

### Запуск в Docker

Приложение упаковывается в Docker-контейнер на основе исполняемого JAR (multi-stage `Dockerfile`: сборка на `maven:3.9.9-eclipse-temurin-21`, запуск на `eclipse-temurin:21-jre-alpine`).

Собрать образ:

```bash
docker build -t my-market-app .
```

Запустить контейнер с проброшенным портом 8080:

```bash
docker run --rm -p 8080:8080 --name my-market-app my-market-app
```

После запуска приложение доступно в браузере по адресу: <http://localhost:8080>

Остановить контейнер: `Ctrl+C` (или `docker stop my-market-app` в другом терминале).

## Тесты

```bash
./mvnw test
```

Покрыты сервисы, контроллеры, репозитории и сквозные сценарии:

- `ItemServiceImplTest` — `@SpringBootTest`: выдача страницы с параметрами по умолчанию, группировка по 3, поиск/сортировка/пагинация, изменение количества (`PLUS`/`MINUS`/`DELETE`), ошибки, корзина и итоговая сумма.
- `OrderServiceImplTest` — `@SpringBootTest`: список заказов, заказ по id, оформление заказа из корзины и обнуление количеств, пустая корзина.
- `ItemImportServiceImplTest` — модульные тесты CSV-импорта: заголовок, кавычки, необязательное количество, ошибки с номером строки и атомарность.
- `ItemControllerTest` — `@WebMvcTest`: витрина `/` и `/items`, карточка товара, изменение количества с сохранением фильтров, корзина, импорт CSV (успех и ошибки).
- `OrderControllerTest` — `@WebMvcTest`: список заказов, страница заказа, `POST /buy`.
- `ItemRepositoryTest` — `@DataJpaTest`: поиск по названию/описанию без учёта регистра, выборка товаров с положительным количеством.
- `ShopFlowIntegrationTest` — `@SpringBootTest` + `MockMvc`: рендеринг витрины из `data.sql`, полный сценарий «добавил в корзину → купил → страница заказа → список заказов», импорт CSV через HTTP.

## HTTP-эндпоинты

| Метод | Путь | Назначение |
|-------|------|------------|
| `GET` | `/` | Витрина товаров. Параметры: `search`, `sort` (`NO`/`ALPHA`/`PRICE`), `pageNumber`, `pageSize` |
| `GET` | `/items` | То же, что `/`; используется навигацией и редиректами |
| `POST` | `/items` | Изменение количества товара со страницы витрины (`action`: `PLUS`/`MINUS`/`DELETE`), редирект обратно с сохранением фильтров |
| `POST` | `/items/import` | Импорт товаров из CSV-файла (`multipart/form-data`, поле `file`) |
| `GET` | `/items/{id}` | Карточка товара |
| `POST` | `/items/{id}` | Изменение количества товара с карточки |
| `GET` | `/cart/items` | Корзина с итоговой суммой |
| `POST` | `/cart/items` | Изменение количества / удаление товара в корзине |
| `POST` | `/buy` | Оформление заказа из корзины, редирект на `/orders/{id}?newOrder=true` |
| `GET` | `/orders` | Список заказов |
| `GET` | `/orders/{id}` | Детали заказа; `newOrder=true` показывает сообщение об успешной покупке |

## Модель данных

- **Item** — товар: `id`, `title`, `description`, `imgPath`, `price`, `count`.
  Поле `count` одновременно хранит количество товара в корзине: корзина — это товары с `count > 0`.
- **Order** — заказ: `id` и список позиций; сумма считается как сумма `price * count` по позициям.
- **OrderItem** — позиция заказа: ссылка на `Order` и `Item`, зафиксированные на момент покупки `price` и `count`.

DTO:

- **ItemDto** (`id`, `title`, `price`, `count`) — позиция заказа для шаблонов.
- **Paging** (`pageSize`, `pageNumber`, `hasPrevious`, `hasNext`) — состояние пагинации.

## Импорт товаров

На странице витрины доступна форма «Импорт товаров (CSV)»: выберите CSV-файл и нажмите «Загрузить» (`POST /items/import`). После успешной загрузки на витрине появится сообщение «Импортировано товаров: N», при ошибке — описание проблемы с номером строки.

Формат CSV (UTF-8, разделитель — запятая, поля с запятыми можно брать в двойные кавычки):

```csv
title,description,imgPath,price,count
"Плед флисовый","Мягкий плед 150×200 см, серый",images/backpack.svg,1490,0
Термос,Термос 500 мл с двойными стенками,images/mug.svg,1290,0
```

Колонки: `title` — название (обязательно), `description` — описание, `imgPath` — путь к изображению относительно `static` (обязательно), `price` — цена в рублях (целое неотрицательное число, обязательно), `count` — начальное количество в корзине (необязательно, по умолчанию 0). Первая строка-заголовок необязательна. Пример файла: `samples/items.csv`.

Импорт атомарный: если хотя бы в одной строке ошибка, товары не сохраняются.

## Начальные данные

При старте приложения Hibernate создаёт схему встроенной H2-базы в памяти, после чего выполняется `src/main/resources/data.sql`: загружаются 8 демонстрационных товаров с нулевым количеством в корзине. Изображения товаров лежат в `src/main/resources/static/images` и отдаются по путям вида `/images/ball.svg`.

Поскольку база встроенная и работает в памяти, данные не сохраняются между перезапусками, а `data.sql` выполняется заново при каждом старте.

## Конфигурация

Настройки находятся в `src/main/resources/application.properties`:

- `spring.jpa.defer-datasource-initialization=true` — `data.sql` выполняется после создания схемы Hibernate;
- `spring.sql.init.mode=always` — инициализация данными включена для любой базы.
