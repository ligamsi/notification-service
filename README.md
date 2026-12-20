# Notification Service

Микросервис для обработки событий пользователей и отправки email-уведомлений.

Сервис получает события из Apache Kafka, обрабатывает операции создания и удаления пользователей и отправляет соответствующие письма через SMTP (Mail.ru).

## Основные возможности

- Получение событий `CREATED` и `DELETED` из Kafka.
- Отправка email-уведомлений через SMTP.
- Идемпотентная обработка событий с использованием PostgreSQL.
- Повторная обработка сообщений при возникновении ошибок (Retry).
- Отправка сообщений, которые не удалось обработать, в Dead Letter Topic (DLT).
- Модульное и интеграционное тестирование.

## Используемые технологии

- **Java 21** - язык программирования.
- **Spring Boot 4.2.0** - основной фреймворк.
- **Spring Cloud 2026.0.0** - интеграция с микросервисной инфраструктурой.
- **Spring Cloud Config Client** - получение внешней конфигурации.
- **Spring Cloud Netflix Eureka Client** - регистрация в Service Discovery.
- **Spring Kafka** - интеграция с Apache Kafka.
- **Apache Kafka 4.1.1** - брокер сообщений.
- **Spring Data JPA** - работа с базой данных.
- **PostgreSQL 17** - хранение обработанных событий.
- **Spring Mail** - отправка email.
- **Maven** - сборка проекта и управление зависимостями.
- **JUnit 5** - модульное тестирование.
- **Mockito** - создание mock-объектов в тестах.
- **Testcontainers** - интеграционное тестирование с использованием Docker.

## Архитектура взаимодействия

Сервис работает совместно с `user-service`.

1. Пользователь создаётся или удаляется через REST API `user-service`.
2. `user-service` отправляет событие в Kafka.
3. `notification-service` получает событие из топика `user-events`.
4. Сервис проверяет корректность события и его уникальный идентификатор `eventId`.
5. Проверяется, обрабатывалось ли событие ранее.
6. Если событие новое, отправляется соответствующее email-уведомление.
7. Идентификатор обработанного события сохраняется в PostgreSQL.

## Настройка приложения

Перед запуском необходимо настроить PostgreSQL, Kafka, SMTP, а также запустить Config Server и Eureka.

Настройки приложения находятся во внешней конфигурации `config-server/config-repo/notification-service.yml`. Локальный `application.properties` содержит только имя приложения и импорт конфигурации из Config Server (`http://localhost:8888`).

### Переменные окружения

Приложение использует следующие переменные окружения:

| Переменная | Назначение |
|---|---|
| `DB_PASSWORD` | Пароль пользователя PostgreSQL |
| `MAIL_USERNAME` | Email-адрес Mail.ru |
| `MAIL_PASSWORD` | Пароль приложения Mail.ru для SMTP |

Необходимо указать эти переменные в конфигурации запуска приложения.

### PostgreSQL

Создайте отдельную базу данных:

```sql
CREATE DATABASE notification_service;
```

Настройки подключения находятся в `config-server/config-repo/notification-service.yml`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/notification_service
spring.datasource.username=postgres
spring.datasource.password=${DB_PASSWORD}
```

Hibernate автоматически создаёт и обновляет таблицы на основе JPA-сущностей благодаря настройке:

```properties
spring.jpa.hibernate.ddl-auto=update
```

Для хранения идентификаторов обработанных событий используется таблица `processed_events`.

### Apache Kafka

Для работы приложения необходим запущенный Kafka broker.

Адрес подключения:

```properties
spring.kafka.bootstrap-servers=localhost:9092
```

Kafka запускается через Docker Compose из проекта `user-service`.

Используемые топики:

| Топик | Назначение |
|---|---|
| `user-events` | События создания и удаления пользователей |
| `user-events-dlt` | События, которые не удалось обработать после повторных попыток |

Consumer использует группу:

```properties
spring.kafka.consumer.group-id=notification-service
```

### SMTP (Mail.ru)

Для отправки писем используется SMTP-сервер Mail.ru. Параметры находятся в `config-server/config-repo/notification-service.yml`:

```properties
spring.mail.host=smtp.mail.ru
spring.mail.port=465
spring.mail.username=${MAIL_USERNAME}
spring.mail.password=${MAIL_PASSWORD}
```

Используется SSL-соединение. Для авторизации необходим пароль приложения Mail.ru.

## Запуск приложения

### Требования

Перед запуском убедитесь, что установлены:

- Java 21 или новее.
- Docker Desktop.
- PostgreSQL 17.
- Запущенный Kafka broker.

### Порядок запуска

1. Запустите Docker Desktop и Kafka через Docker Compose из проекта `user-service`.
2. Убедитесь, что PostgreSQL запущен и база `notification_service` создана.
3. Настройте переменные окружения `DB_PASSWORD`, `MAIL_USERNAME` и `MAIL_PASSWORD`.
4. Запустите `discovery-server` (порт `8761`).
5. Запустите `config-server` (порт `8888`).
6. Запустите приложение через IntelliJ IDEA или Maven.

Для запуска через Maven:

```bash
./mvnw spring-boot:run
```

В Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

После запуска приложение будет доступно на порту **8081** и зарегистрируется в Eureka.

### Адреса сервисов

| Компонент | Адрес |
|---|---|
| Eureka Dashboard | `http://localhost:8761/` |
| Config Server | `http://localhost:8888` |
| API Gateway | `http://localhost:8082` |
| notification-service | `http://localhost:8081` |

`notification-service` не имеет публичного REST API и работает как Kafka consumer. В API Gateway настроен маршрут `/api/notifications/**` с Circuit Breaker и fallback `/fallback/notification-service`.

Проверить работу REST API через Gateway можно на примере `user-service`:

```powershell
curl.exe http://localhost:8082/api/users
curl.exe http://localhost:8082/api/users/1
```

## Обработка событий

Сервис поддерживает два типа событий:

| Операция | Действие |
|---|---|
| `CREATED` | Отправка письма об успешном создании аккаунта |
| `DELETED` | Отправка письма об удалении аккаунта |

Каждое событие содержит:

- `eventId` - уникальный идентификатор события типа UUID.
- `email` - email пользователя.
- `operation` - тип операции (`CREATED` или `DELETED`).

## Идемпотентность

Для предотвращения повторной обработки одного и того же события используется уникальный `eventId`.

Перед отправкой письма сервис пытается сохранить идентификатор события в PostgreSQL.

Вставка выполняется с помощью SQL-запроса:

```sql
INSERT INTO processed_events (event_id)
VALUES (:eventId)
ON CONFLICT DO NOTHING;
```

Если событие уже обрабатывалось, повторная вставка не выполняется и email повторно не отправляется.

Таким образом, повторная доставка одного Kafka-события не приводит к повторной отправке письма в обычном сценарии обработки.

## Retry и Dead Letter Topic

Если во время обработки события возникает ошибка, Spring Kafka повторяет попытку обработки.

Текущая конфигурация:

- 3 повторные попытки.
- Интервал между попытками - 2 секунды.
- Всего до 4 попыток обработки, включая первоначальную.

Если все попытки завершаются ошибкой, событие отправляется в топик `user-events-dlt`.

Это позволяет не терять сообщения, которые не удалось обработать автоматически.

## Тестирование

Для запуска всех тестов используйте Maven:

```bash
./mvnw test
```

В Windows:

```powershell
.\mvnw.cmd test
```

В проекте используются:

- **JUnit 5** - написание тестов.
- **Mockito** - изоляция тестируемых компонентов от внешних зависимостей.
- **Testcontainers** - запуск Kafka и PostgreSQL в Docker для интеграционного тестирования.

Для интеграционных тестов требуется работающий Docker Desktop. Тестовая конфигурация находится в `src/test/resources/application.properties`: Config Server и Eureka отключены, а PostgreSQL и Kafka запускаются через Testcontainers.

## Структура проекта

```text
src/
├── main/
│   ├── java/com/example/notificationservice/
│   │   ├── config/          # Конфигурация Kafka
│   │   ├── email/           # Отправка email
│   │   ├── event/           # Kafka Consumer и события
│   │   ├── idempotency/     # Идемпотентность и работа с БД
│   │   └── NotificationServiceApplication.java
│   └── resources/
│       └── application.properties
└── test/
    └── java/com/example/notificationservice/
        ├── config/          # Интеграционные тесты Kafka
        ├── idempotency/     # Тесты обработки событий
        └── ...
```

## Связанные проекты

- **user-service** - REST API для управления пользователями и отправки событий в Kafka.
- **notification-service** - получение событий из Kafka и отправка email-уведомлений.
- **api-gateway** - единая точка входа и маршрутизация запросов к микросервисам.
- **discovery-server** - Eureka Server для регистрации и обнаружения сервисов.
- **config-server** - внешняя конфигурация сервисов.