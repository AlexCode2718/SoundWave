# SoundWave — музыкальный сервис

Учебно-демонстрационный full-stack проект: музыкальный веб-сервис в духе Spotify.

## Архитектура

```
┌─────────────────────┐      ┌─────────────────────┐
│  Web-клиент (Vaadin)│      │ Desktop-клиент      │
│  Java, порт 8081    │      │ Python + Flet       │
└─────────┬───────────┘      └─────────┬───────────┘
          │  HTTP / REST / JSON        │  HTTP / REST / JSON
          ▼                            ▼
┌──────────────────────────────────────────────────┐
│           Backend — REST API                     │
│           Java + Spring Boot, порт 8080          │
└─────────────────────┬────────────────────────────┘
                      │  JDBC
                      ▼
┌──────────────────────────────────────────────────┐
│           PostgreSQL 16+, порт 5432              │
│           БД: soundwave (8 таблиц)               │
└──────────────────────────────────────────────────┘
```

Техническое задание — в файле [TZ.md](TZ.md).

## Компоненты

| Каталог | Что это | Стек | Порт |
|---|---|---|---|
| `backend/` | REST API + миграции БД | Java, Spring Boot, Gradle, Flyway, PostgreSQL | 8080 |
| `web-client/` | Веб-клиент | Java, Vaadin, Gradle | 8081 |
| `desktop-client/` | Десктоп-клиент (MVC) | Python, Flet | — |
| `docker-compose.yml` | PostgreSQL 16 | Docker | 5432 |

## Запуск

### 1. База данных

```bash
docker compose up -d
```

### 2. Backend (порт 8080)

```bash
cd backend
./gradlew bootRun
```

Flyway автоматически применит миграции. Swagger UI:
http://localhost:8080/swagger-ui.html

### 3. Web-клиент (порт 8081)

```bash
cd web-client
./gradlew bootRun
```

### 4. Desktop-клиент

```bash
cd desktop-client
python -m venv .venv
.venv\Scripts\activate
pip install -r requirements.txt
python main.py
```

## Демо-доступы

| Логин | Пароль | Роль |
|---|---|---|
| `user` | `user` | пользователь |
| `admin` | `admin` | администратор |