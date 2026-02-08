# Агрегатор Парсинга Цен

Демо-проект на **Spring Boot 3 (MVC)**, который парсит карточки товаров по URL и сохраняет снимки данных в H2.

## Что делает приложение

- принимает список URL и запускает пакетный парсинг;
- для каждого URL сохраняет:
  - `title`
  - `shortDescription`
  - `price`
  - `currency`
  - `publishDate`
  - `parsedAt`
  - `status`
  - `error`
- хранит результаты в H2 через Spring Data JPA;
- поддерживает эндпоинты:
  - `POST /tasks`
  - `GET /tasks/{jobId}`
  - `POST /parse`
  - `GET /answer`
- раз в минуту планировщик перепарсивает активные источники.

## Техническая часть

- кастомный `ThreadPoolExecutor`:
  - `corePoolSize=8`
  - очередь `ArrayBlockingQueue(200)`
  - имена потоков `parser-%d`
  - политика отклонения `CallerRunsPolicy`
- `ConcurrentHashMap<UUID, JobProgress>` для прогресса задач;
- `AtomicInteger` для счетчиков успехов и ошибок;
- `Semaphore` (3 одновременных запроса на домен);
- `CountDownLatch` для ожидания завершения пачки;
- daemon-поток мониторинга пула;
- корректный shutdown через `@PreDestroy`.

## Требования

- Java 17+
- Maven 3.9+

## Запуск

```bash
mvn spring-boot:run
```

Приложение поднимется на `http://localhost:8080`.

H2 Console: `http://localhost:8080/h2-console`  
JDBC: `jdbc:h2:mem:parserdb`  
Логин: `sa`  
Пароль: пустой

## Проверка через curl

### 1. Создать задачу парсинга

```bash
curl -X POST http://localhost:8080/tasks \
  -H "Content-Type: application/json" \
  -d "{\"urls\":[\"http://localhost:8080/test-pages/1\",\"http://localhost:8080/test-pages/2\"],\"force\":false}"
```
$body = '{"urls":["http://localhost:8080/test-pages/1","http://localhost:8080/test-pages/2"],"force":false}'
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/tasks" -ContentType "application/json" -Body $body


Пример ответа:

```json
{"jobId":"6f1f6c1f-7052-4eb8-9ac8-c3a537f60b90"}
```

### 2. Посмотреть прогресс задачи

```bash
curl http://localhost:8080/tasks/6f1f6c1f-7052-4eb8-9ac8-c3a537f60b90
```

### 3. Получить результаты

```bash
curl "http://localhost:8080/answer?page=0&size=20&sort=parsedAt,desc"
```

Пример с фильтрами:

```bash
curl "http://localhost:8080/answer?page=0&size=20&sort=parsedAt,desc&status=OK&minPrice=700&maxPrice=2000&sourceContains=test-pages"
```

Параллельный режим пост-фильтрации:

```bash
curl "http://localhost:8080/answer?page=0&size=20&sort=parsedAt,desc&status=OK&mode=parallel"
```

### 4. Разовый парсинг

```bash
curl -X POST http://localhost:8080/parse \
  -H "Content-Type: application/json" \
  -d "{\"url\":\"http://localhost:8080/test-pages/1\"}"
```

### 5. Проверка планировщика

Подождите около минуты и снова запросите `/answer`:

```bash
curl "http://localhost:8080/answer?page=0&size=50&sort=parsedAt,desc"
```

После срабатывания планировщика записей станет больше.

## Тесты

```bash
mvn test
```

В проекте есть:

- unit-тест парсера HTML;
- интеграционный тест потока `POST /tasks -> GET /tasks/{jobId} -> GET /answer`.
