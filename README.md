# 🗂️ Mini Jira

Лёгкий клон Jira на **Spring Boot 3 + Vaadin 24**, с JWT-аутентификацией, Redis-кэшем, Kafka-событиями и PostgreSQL.

---

## 🚀 Технологический стек

| Слой | Технология |
|---|---|
| Backend | Spring Boot 3.4, Spring Security, Spring Data JPA |
| Frontend | Vaadin 24 (Flow) |
| База данных | PostgreSQL 16 + Flyway |
| Кэш | Redis 7 |
| Очередь | Apache Kafka (Confluent 7.6) |
| Аутентификация | JWT (jjwt 0.12) |
| API-документация | SpringDoc OpenAPI / Swagger UI |
| Rate Limiting | Bucket4j |
| Сборка | Gradle 8, Java 21 |
| Контейнеризация | Docker + Docker Compose |

---

## ⚡ Быстрый старт (Docker Compose)

### 1. Клонировать репозиторий

```bash
git clone https://github.com/<your-username>/mini-jira.git
cd mini-jira
```

### 2. Настроить переменные окружения

```bash
cp .env.example .env
# Откройте .env и замените значения по умолчанию на свои
```

> ⚠️ Файл `.env` содержит секреты — **не коммитьте его в git** (он уже добавлен в `.gitignore`).

### 3. Запустить все сервисы

```bash
docker compose up --build
```

Приложение будет доступно по адресу: **http://localhost:8080**

Swagger UI: **http://localhost:8080/swagger-ui.html**

---

## 🛠️ Локальная разработка (без Docker)

### Требования

- Java 21+
- PostgreSQL 16 (локально или через Docker)
- Redis 7
- Kafka (опционально)

### Запуск инфраструктуры через Docker

```bash
# Только инфраструктура без приложения
docker compose up postgres redis zookeeper kafka
```

### Запуск приложения

```bash
./gradlew bootRun
```

---

## 📁 Структура проекта

```
src/main/java/ru/mishka_medved/jira/
├── config/          # Spring-конфигурации (Security, Redis, Kafka, Swagger)
├── controller/      # REST-контроллеры (Auth, Project, Task, Comment)
├── dto/             # DTO запросов и ответов
├── entity/          # JPA-сущности
├── enums/           # Role, TaskStatus, Priority
├── exception/       # Глобальный обработчик ошибок
├── filter/          # JWT-фильтр, Rate Limit фильтр
├── kafka/           # Producer, Consumer, события задач
├── repository/      # Spring Data репозитории
├── security/        # JwtService, UserDetailsServiceImpl
├── service/         # Бизнес-логика
├── specification/   # JPA Specification для фильтрации задач
└── vaadin/          # UI-слой (Views, Layouts, SessionStore)
    ├── view/        # LoginView, DashboardView, ProjectView, TaskDetailView
    └── layout/      # MainLayout
```

---

## 🔑 Переменные окружения

| Переменная | Описание | Пример |
|---|---|---|
| `POSTGRES_DB` | Имя базы данных | `mini_jira` |
| `POSTGRES_USER` | Пользователь БД | `postgres` |
| `POSTGRES_PASSWORD` | Пароль БД | `secret` |
| `REDIS_HOST` | Хост Redis | `redis` |
| `REDIS_PORT` | Порт Redis | `6379` |
| `KAFKA_BOOTSTRAP_SERVERS` | Адрес Kafka | `kafka:9092` |
| `JWT_SECRET` | Секрет для подписи JWT (≥32 символа) | `...` |
| `JWT_EXPIRATION_MS` | Время жизни токена (мс) | `86400000` |
| `RATE_LIMIT_CAPACITY` | Ёмкость bucket4j | `60` |
| `RATE_LIMIT_REFILL_TOKENS` | Токены пополнения | `60` |
| `RATE_LIMIT_REFILL_SECONDS` | Интервал пополнения (сек) | `60` |

---

## 📋 API

| Метод | Путь | Описание |
|---|---|---|
| `POST` | `/api/auth/register` | Регистрация |
| `POST` | `/api/auth/login` | Вход, получение JWT |
| `GET` | `/api/projects` | Список проектов |
| `POST` | `/api/projects` | Создать проект |
| `GET` | `/api/tasks` | Список задач (с фильтрами) |
| `POST` | `/api/tasks` | Создать задачу |
| `PATCH` | `/api/tasks/{id}/status` | Изменить статус |
| `PATCH` | `/api/tasks/{id}/assignee` | Назначить исполнителя |
| `GET` | `/api/tasks/{id}/comments` | Комментарии к задаче |
| `POST` | `/api/tasks/{id}/comments` | Добавить комментарий |

Полная документация: **http://localhost:8080/swagger-ui.html**

---

## 🐳 Docker-образ вручную

```bash
# Сборка
docker build -t mini-jira:latest .

# Запуск (с уже запущенной инфраструктурой)
docker run -p 8080:8080 --env-file .env mini-jira:latest
```
---