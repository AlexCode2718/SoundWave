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
| `backend/` | REST API + миграции БД | Java 17+, Spring Boot 3.5.x, Gradle, Flyway, PostgreSQL | 8080 |
| `web-client/` | Веб-клиент | Java 17+, Vaadin 24.x, Gradle | 8081 |
| `desktop-client/` | Десктоп-клиент (MVC) | Python 3.11+, Flet 1.x, flet-audio, httpx | — |
| `docker-compose.yml` | PostgreSQL 16 | Docker | 5432 |

## Демо-доступы

| Логин | Пароль | Роль |
|---|---|---|
| `user` | `user` | пользователь |
| `admin` | `admin` | администратор |

## Запуск

### 0. Настройки окружения

Скопируйте `.env.example` в `.env` и укажите свои значения (файл `.env`
не коммитится). Backend читает его автоматически, docker compose — тоже:

```
DB_NAME=soundwave
DB_URL=jdbc:postgresql://localhost:5432/soundwave
DB_USERNAME=soundwave
DB_PASSWORD=<пароль вашего PostgreSQL>
JWT_SECRET=<секрет не короче 32 символов>
```

Если у вас локальный PostgreSQL с другим паролем — просто укажите его в
`DB_PASSWORD` (переменные окружения имеют приоритет над `.env`).

### 1. База данных

Вариант А — Docker:

```bash
docker compose up -d
```

Вариант Б — локальный PostgreSQL: создайте БД `soundwave` и пользователя
`soundwave` (или укажите свои значения через `.env` / переменные окружения).

### 2. Backend (порт 8080)

```bash
cd backend
./gradlew bootRun        # Windows: gradlew.bat bootRun
```

Flyway автоматически применит миграции (`V1` — схема, `V2` — тестовые данные,
`V3` — обложки треков и плейлистов). Swagger UI:
http://localhost:8080/swagger-ui.html

Если порт 8080 занят, запустите на другом: `SERVER_PORT=8090 ./gradlew bootRun`
(и укажите адрес backend клиентам через `SOUNDWAVE_API_URL`).

### 3. Web-клиент (порт 8081)

```bash
cd web-client
./gradlew bootRun
```

Откройте http://localhost:8081 (первый запуск может быть медленным —
Vaadin собирает frontend). Если backend на другом порту:

```powershell
$env:SOUNDWAVE_API_URL = "http://localhost:8090"   # Windows PowerShell
./gradlew bootRun
```

### 4. Desktop-клиент

```bash
cd desktop-client
python -m venv .venv
.venv\Scripts\activate      # Windows
pip install -r requirements.txt
python main.py
```

Подробнее — в `desktop-client/README.md`.

## Структура БД (8 таблиц)

`users`, `artists`, `albums`, `tracks`, `playlists`, `playlist_tracks`,
`reviews`, `listening_history` — подробнее в ТЗ (раздел 4) и в
`backend/src/main/resources/db/migration/`. У таблиц `tracks` и `playlists`
есть собственная обложка (`cover_url`, миграция V3).