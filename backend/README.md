# SoundWave Backend

REST API музыкального сервиса SoundWave.

## Стек

- Java 17+, Spring Boot 3.5.x (Web, Data JPA, Security, Validation)
- PostgreSQL 16+ (локально или через `docker compose` в корне репозитория)
- Gradle (Kotlin DSL), Gradle wrapper
- Flyway (миграции), JJWT (JWT-аутентификация), springdoc-openapi (Swagger UI)
- JUnit 5 + Mockito + MockMvc (H2 для интеграционных тестов)

## Запуск

```bash
cd backend
./gradlew bootRun        # Windows: gradlew.bat bootRun
```

- Порт по умолчанию: **8080** (переопределяется переменной `SERVER_PORT`).
- Подключение к БД: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` (дефолты —
  `jdbc:postgresql://localhost:5432/soundwave`, `soundwave`/`soundwave`).
  Переменные можно держать в файле `.env` в корне репозитория — backend
  читает его автоматически (`spring.config.import`); приоритет у переменных
  окружения.
- Flyway автоматически применяет `V1__create_tables.sql` (схема, 8 таблиц),
  `V2__seed_data.sql` (тестовые данные) и `V3__add_cover_urls.sql`
  (обложки треков и плейлистов).
- JWT: `JWT_SECRET` (дефолт только для разработки; если секрет короче
  32 символов, ключ выводится из него через SHA-256), `JWT_EXPIRATION_HOURS` (24).

## Загрузка файлов

- `POST /api/v1/files/upload` (multipart, поле `file`) — загрузить аудиофайл
  или изображение; требуется аутентификация. Ответ: `{"url": "/api/v1/files/<имя>", "kind": "audio|image"}`.
- Файлы хранятся в каталоге `app.upload.dir` (по умолчанию `uploads/`,
  переменная `UPLOAD_DIR`) и отдаются публично по `app.upload.public-path`
  (`/api/v1/files/**`).
- Допустимые форматы: аудио — mp3, wav, ogg, flac, m4a, aac, webm
  (до 50 МБ, `UPLOAD_MAX_AUDIO_SIZE`); изображения — jpg, png, gif, webp
  (до 5 МБ, `UPLOAD_MAX_IMAGE_SIZE`). Имя файла генерируется (UUID),
  исходное имя используется только для расширения.
- Полученный URL подставляется в `audioUrl`/`coverUrl`/`avatarUrl` сущностей
  (треки, альбомы, плейлисты, исполнители, профили). При замене или удалении
  сущности её загруженные файлы удаляются с диска (best-effort).

## Точка входа API

- База: `/api/v1`
- Swagger UI: http://localhost:8080/swagger-ui.html
- Описание API: http://localhost:8080/v3/api-docs

## Структура

```
src/main/java/com/soundwave/backend/
├── config/       # SecurityConfig, OpenApiConfig
├── controller/   # REST-контроллеры (тонкие)
├── service/      # бизнес-логика (интерфейсы + impl)
├── repository/   # Spring Data JPA
├── entity/       # JPA-сущности (8 таблиц)
├── dto/          # request/, response/, common/PageResponse
├── mapper/       # ручные мапперы entity ↔ DTO
├── exception/    # NotFoundException, ConflictException, GlobalExceptionHandler
├── security/     # JwtService, JwtAuthenticationFilter, SecurityUser
└── util/         # Sorts, Pages
```

## Тесты

```bash
./gradlew test
```

Юнит-тесты сервисов (Mockito) и интеграционные тесты контроллеров
(MockMvc + H2). Для интеграционных тестов PostgreSQL не требуется.

## Демо-доступы (из сида)

| Логин | Пароль | Роль |
|---|---|---|
| `admin` | `admin` | ADMIN |
| `user` | `user` | USER |
