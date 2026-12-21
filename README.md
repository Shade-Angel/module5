# Проект 5. Deal Radar

CLI-утилита, которая ищет лучшую цену на товар. Берёт список товаров из конфига,
параллельно опрашивает несколько партнёрских HTTP API, приводит их разношёрстные
ответы к единой модели, выбирает лучшее предложение и поднимает алерт, если цена
упала ниже целевой:

```text
deal-radar --config config.json --product headphones-x

provider-a -> OK
provider-b -> OK
provider-c -> не ответил

Лучшее предложение: provider-b
Алерт: цена ниже целевой
```

Реальные сайты парсить не нужно: все партнёры живут на mock-сервере, который
**уже написан и лежит в проекте**.

Это самый «продакшеновый» проект курса. Здесь появляются паттерны, с которыми
работают каждый день: адаптеры под чужие форматы, параллельные запросы, timeout
и retry, частичная деградация («один партнёр упал — остальные работают»)
и деньги, которые нельзя считать через `double`.

Задание разбито на три merge request'а. Делай их по очереди.

---

## Быстрый старт

```bash
./gradlew run     # запустить программу
./gradlew check   # тесты и линтеры — ровно то, что проверяет CI
```

Нужен **JDK 25 или новее**. Gradle ставить не нужно — в проекте лежит `gradlew`,
он скачает нужную версию сам.

## Где что лежит

| Файл | О чём |
|---|---|
| [TASK.md](TASK.md) | Задание: этапы MR1–MR3, обязательные тесты, баллы |
| [HELP.md](HELP.md) | Работа с шаблоном: установка, команды, IDEA, линтеры, как сдавать |

Свой код складывай в `src/main/java/academy/dealradar/`.

**Этот файл — твой.** Опиши здесь, что получилось, как это запускать и какие
решения ты принял. Обновление README входит в чеклист каждого merge request'а.


## MR1: Один провайдер и модель оффера
<p style="color: red">Что сделано</p>

<p style="padding-left: 50px; border: 1px solid red">Доменная модель и валидация:</p>

- Реализован record Money с хранением суммы в минимальных единицах - копейки и без double/float.
- Валидация всех конфигурационных классов (AppConfig, ProviderConfig, ProductConfig) и доменных моделей (Offer, Money) с проверками на null, пустые строки и отрицательные значения.

<p style="padding-left: 50px; border: 1px solid red">HTTP-клиент и Адаптер</p>

- ProviderClient - типизированный клиент на базе java.net.http.HttpClient с настройкой connectTimeout и timeout на запрос.
- Создан интерфейс ProviderAdapter и его реализация ProviderAAdapter для парсинга специфичного JSON-формата провайдера A.
- Использован DTO (ProviderAResponse) через Jackson. Пустой JSON ({}) или отсутствие цены возвращают пустой список List.of().

<p style="padding-left: 50px; border: 1px solid red">CLI и обработка ошибок</p>

- DealRadarCommand - реализация CLI на базе picocli с поддержкой флагов --config, --product, --all.
- Коды возврата программы: 0 (успех), 1 (непредвиденная ошибка), 2 (некорректные аргументы или валидация конфига).
- Ошибки сетевого запроса или парсинга перехватываются и логируются в консоль, не прерывая обработку остальных товаров.

## Структура проекта (MR1):
| Файл | О чём |
| :--- | :--- |
|Main.java                                  | Точка входа в программу, инициализация picocli.CommandLine                        |
|cli/DealRadarCommand.java                  | Логика CLI, управление запросами и форматированный вывод в консоль                |
|config/AppConfig.java                      | Корневая конфигурация с валидацией timeout, retryCount и списков                  |
|config/ProviderConfig.java                 | Record с валидацией id и url провайдера                                           |
|config/ProductConfig.java                  | Record с валидацией id и targetPrice товара                                       |
|model/Money.java                           | Модель с amount (long, копейки) и currency (String)                               |
|model/Offer.java                           | Доменная модель предложения                                                       |
|client/ProviderClient.java                 | HTTP-клиент с таймаутами и проверкой статус-кодов (>= 400)                        |
|adapter/ProviderAdapter.java               | Интерфейс адаптера                                                                |
|adapter/ProviderAAdapter.java              | Реализация адаптера для формата провайдера A через Jackson DTO                    |
|mandatory/mr1/ConfigAndProviderTest.java   | Обязательные тесты                                                                |
|CasesTest.java                             | Свот тесты на граничные условия (пустой JSON, null-валюта, inStock: false)        |


<br>
# MR2: Три провайдера, адаптеры, устойчивость

<p style="color: red">Что сделано</p>

<p style="padding-left: 50px; border: 1px solid red">Адаптеры под три формата:</p>

- `ProviderBAdapter` - новый адаптер формата B с массивом items и вложенными cost/shipping
- `ProviderCAdapter` - новый адаптер C, массив offers в snake_case (`@JsonProperty`), цены сразу в копейках
- `ProviderAdapters` - лист провайдеров, нужен для свободного добавления других новых провайдеров
- `AdapterParseException` - единая ошибка разбора, где битый JSON уходит в providerErrors и не роняет программу

<p style="padding-left: 50px; border: 1px solid red">Устойчивость:</p>

- `ProviderHttpException` IOException со статус-кодом ответа
- `RetryingProviderClient` retry логика только временных ошибок (429, 5xx), retryCount из конфига
- `DealRadarService` отвечает за  параллельный опрос всех провайдеров на виртуальных потоках
- Частичная деградация, ошибка упавшего провайдера фиксируется в `providerErrors`, живые источники работают дальше, запуск успешен (код 0), если жив хотя бы один

<p style="padding-left: 50px; border: 1px solid red">Выбор лучшего предложения:</p>

- Реализуются по правилам и приоритетам только доступные -> нужная валюта -> минимальная цена -> меньший срок доставки -> меньший providerId

## Структура проекта (MR2, новое и изменённое):

| Файл | О чём |
| :--- | :--- |
| `adapter/AdapterParseException.java`      | Ошибка разбора ответа провайдера |
| `adapter/ProviderBAdapter.java`           | Адаптер формата B (items/cost/shipping) |
| `adapter/ProviderCAdapter.java`           | Адаптер формата C (offers, snake_case) |
| `adapter/ProviderAdapters.java`           | Реестр адаптеров по id провайдера |
| `client/ProviderHttpException.java`       | IOException со статус-кодом |
| `client/RetryingProviderClient.java`      | Retry логика для 429 и 5xx |
| `model/ProviderError.java`                | Ошибка провайдера для отчёта |
| `model/OfferSelector.java`                | Правила выбора лучшего оффера |
| `service/ProviderResult.java`             | Итог опроса одного провайдера |
| `service/SearchResult.java`               | Итог поиска по товару |
| `service/DealRadarService.java`           | Параллельный опрос на виртуальных потоках |
| `cli/DealRadarCommand.java`               | Опрос всех провайдеров, вывод статусов и лучшего оффера, коды 0/1/2 |
| `mandatory/mr2/...`                       | Обязательные тесты |
| `Mr2CasesTest.java`                       | Свои тесты каталога, валюты и пустой ответ |