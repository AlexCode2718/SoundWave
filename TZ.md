# Техническое задание: «SoundWave» — музыкальный сервис

> **Документ является ТЗ для разработки проекта силами AI-агента (opencode).**
> Реализовывать строго по этому документу. Если какое-то решение не описано явно — принимать разумное решение по аналогии с остальной частью ТЗ и зафиксировать его в README соответствующего модуля.

---

## 1. Общая информация

| Параметр | Значение |
|---|---|
| Название проекта | **SoundWave** — музыкальный веб-сервис (аналог упрощённого Spotify) |
| Тип | Учебно-демонстрационный full-stack проект из трёх приложений + БД |
| Язык интерфейсов | Русский |
| Дата составления | 2026-12-08 |
| Версия документа | 1.1 (вычитано и дополнено) |

### 1.1. Суть проекта

Пользователи сервиса «SoundWave» могут:

- регистрироваться и входить в систему (JWT-аутентификация);
- просматривать каталог исполнителей, альбомов и треков; искать их;
- слушать треки (воспроизведение по ссылке на аудиофайл) — с записью факта прослушивания;
- создавать и редактировать плейлисты (личные и публичные), добавлять/убирать треки;
- ставить оценку треку (1–5) и оставлять отзыв;
- смотреть историю своих прослушиваний и топ треков;
- управлять профилем.

Администратор дополнительно может управлять каталогом (создавать/редактировать/удалять исполнителей, альбомы, треки) и просматривать список пользователей.

### 1.2. Состав системы

Система состоит из **трёх независимых приложений** и **одной базы данных**:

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

**Важные архитектурные решения (приняты и обязательны к исполнению):**

1. **Backend** — только REST API + БД. Никакого UI в backend нет.
2. **Web-клиент (Vaadin)** — отдельное Spring Boot-приложение, которое отдаёт UI и ходит в backend API по HTTP (как обычный клиент). НЕ интегрировать Vaadin внутрь backend-приложения.
3. **Desktop-клиент** — отдельное Python-приложение на Flet в архитектуре **MVC**, также ходит в backend API по HTTP.
4. Аудиофайлы **не хранятся** в системе. У трека есть поле `audio_url` — внешняя ссылка на mp3. Для тестовых данных использовать публичные демо-файлы (например, `https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3` … `-16.mp3`).
5. Все три приложения работают локально на одной машине разработчика.

### 1.3. Цели

- Освоить связку Spring Boot + PostgreSQL + REST API.
- Освоить Vaadin (Java-фреймворк веб-UI) как клиента поверх REST API.
- Освоить Python + Flet с честной MVC-архитектурой.
- Спроектировать реляционную БД из 8 связанных таблиц с миграциями.

### 1.4. Вне рамок проекта (out of scope)

- Реальный стриминг, буферизация, качество звука, загрузка аудиофайлов пользователями.
- Платные подписки, платежи.
- Комментарии/лента/социальные функции (кроме отзывов к трекам).
- Мобильные клиенты, «умные» рекомендации (достаточно простого «Топ по прослушиваниям»).
- Избранное (like) — **не делать** отдельную сущность (можно упомянуть в README как возможное развитие проекта).
- Переупорядочивание треков в плейлисте (drag-and-drop): порядок задаётся только моментом добавления.
- Микросервисы, очереди сообщений, кэширующие слои (Redis и т.п.).

---

## 2. Технологический стек

| Компонент | Технологии | Версии (ориентир) |
|---|---|---|
| Backend | Java, Spring Boot (Spring Web, Spring Data JPA, Spring Security, Bean Validation), Gradle (Kotlin DSL), PostgreSQL driver, Flyway, JJWT, springdoc-openapi, Lombok (допустимо), MapStruct (допустимо, опционально) | Java 21 (LTS), Spring Boot 3.5.x, Gradle 8.x, PostgreSQL 16+ |
| Web-клиент | Java, Vaadin (Flow), Gradle (Kotlin DSL), HTTP-клиент для вызовов API (Spring `RestClient` или `java.net.http.HttpClient`) + Jackson | Java 21, Vaadin 24.x (LTS) |
| Desktop-клиент | Python, Flet, расширение `flet-audio` (воспроизведение звука), HTTP-клиент `httpx` | Python ≥ 3.11, Flet 1.x, `flet-audio` (актуальные стабильные версии) |
| БД | PostgreSQL | 16+ |
| Контейнеризация (только БД) | Docker + docker compose | — |

**Требование к актуальности версий:** при реализации использовать актуальные стабильные версии библиотек и следовать их официальной документации на момент реализации (API Flet 1.x, Vaadin 24.x и Spring Boot 3.x могут отличаться от старых примеров в интернете).

---

## 3. Структура репозитория

Корень рабочей папки содержит три проекта и инфраструктуру:

```
test11/
├── TZ.md                      # этот документ
├── README.md                  # общий README: как запустить всё
├── docker-compose.yml         # запуск PostgreSQL
├── .env.example               # пример переменных окружения
├── .gitignore
│
├── backend/                   # Spring Boot REST API
│   ├── build.gradle.kts
│   ├── settings.gradle.kts
│   ├── gradlew / gradlew.bat  # Gradle wrapper (обязателен)
│   ├── src/main/java/...
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   └── db/migration/      # Flyway-миграции
│   └── src/test/java/...
│
├── web-client/                # Vaadin-приложение
│   ├── build.gradle.kts
│   ├── settings.gradle.kts
│   ├── gradlew / gradlew.bat  # Gradle wrapper (обязателен)
│   └── src/main/java/...
│
└── desktop-client/            # Python + Flet (MVC)
    ├── main.py
    ├── requirements.txt
    ├── README.md
    └── src/
        ├── config.py
        ├── models/
        ├── api/
        ├── controllers/
        ├── views/
        └── utils/
```

---

## 4. База данных (PostgreSQL)

### 4.1. Общие требования

- Имя БД: `soundwave`. Пользователь/пароль по умолчанию: `soundwave`/`soundwave` (задаются через `docker-compose.yml` и `.env`).
- Схема мигрируется **только через Flyway** (папка `backend/src/main/resources/db/migration/`). Ручное создание таблиц запрещено.
  - `V1__create_tables.sql` — создание всех 8 таблиц, ограничений и индексов.
  - `V2__seed_data.sql` — тестовые данные (см. 4.5).
- Миграции писать в кодировке UTF-8 (в сид-данных есть русский текст).
- `spring.jpa.hibernate.ddl-auto=validate` (Hibernate только проверяет схему, не создаёт её).
- Все таблицы имеют первичный ключ `id BIGSERIAL` (в том числе связующая `playlist_tracks`).
- Даты/время — `TIMESTAMPTZ`, значения по умолчанию `now()`.
- Роли и жанры хранить как `VARCHAR` с `CHECK`-ограничением (упрощает миграции и работу с DTO).

### 4.2. ER-модель (логическая)

```
users 1───∞ playlists 1───∞ playlist_tracks ∞───1 tracks
  │                                │
  │                                │
  ├───1───∞ reviews ∞───1 tracks   │
  │                                │
  └───1───∞ listening_history ∞───1 tracks
                                       │
artists 1───∞ albums 1───∞ tracks ─────┘
```

- `users` 1:M `playlists`, `reviews`, `listening_history`
- `artists` 1:M `albums`; `albums` 1:M `tracks`
- `playlists` M:M `tracks` через `playlist_tracks`
- `tracks` 1:M `reviews`, `listening_history`

### 4.3. Таблицы (8 штук)

#### 4.3.1. `users` — пользователи

| Колонка | Тип | Ограничения |
|---|---|---|
| id | BIGSERIAL | PK |
| username | VARCHAR(50) | NOT NULL, UNIQUE |
| email | VARCHAR(255) | NOT NULL, UNIQUE |
| password_hash | VARCHAR(255) | NOT NULL (BCrypt-хэш) |
| display_name | VARCHAR(100) | NULL |
| avatar_url | VARCHAR(500) | NULL |
| role | VARCHAR(20) | NOT NULL, DEFAULT `'USER'`, CHECK (`role IN ('USER','ADMIN')`) |
| created_at | TIMESTAMPTZ | NOT NULL, DEFAULT now() |
| updated_at | TIMESTAMPTZ | NOT NULL, DEFAULT now() |

#### 4.3.2. `artists` — исполнители

| Колонка | Тип | Ограничения |
|---|---|---|
| id | BIGSERIAL | PK |
| name | VARCHAR(200) | NOT NULL, UNIQUE |
| biography | TEXT | NULL |
| country | VARCHAR(100) | NULL |
| avatar_url | VARCHAR(500) | NULL |
| created_at | TIMESTAMPTZ | NOT NULL, DEFAULT now() |

#### 4.3.3. `albums` — альбомы

| Колонка | Тип | Ограничения |
|---|---|---|
| id | BIGSERIAL | PK |
| title | VARCHAR(200) | NOT NULL |
| artist_id | BIGINT | NOT NULL, FK → artists(id) ON DELETE CASCADE |
| release_date | DATE | NULL |
| cover_url | VARCHAR(500) | NULL |
| created_at | TIMESTAMPTZ | NOT NULL, DEFAULT now() |

Индекс: `idx_albums_artist (artist_id)`.

#### 4.3.4. `tracks` — треки

| Колонка | Тип | Ограничения |
|---|---|---|
| id | BIGSERIAL | PK |
| title | VARCHAR(200) | NOT NULL |
| album_id | BIGINT | NOT NULL, FK → albums(id) ON DELETE CASCADE |
| track_number | INT | NOT NULL, DEFAULT 1 |
| genre | VARCHAR(50) | NOT NULL, DEFAULT `'OTHER'`, CHECK: значение из списка `POP, ROCK, HIP_HOP, ELECTRONIC, JAZZ, CLASSICAL, EDM, FOLK, OTHER` |
| duration_seconds | INT | NOT NULL, CHECK > 0 |
| audio_url | VARCHAR(500) | NOT NULL |
| plays_count | BIGINT | NOT NULL, DEFAULT 0 (денормализованный счётчик) |
| created_at | TIMESTAMPTZ | NOT NULL, DEFAULT now() |

Индексы: `idx_tracks_album (album_id)`, `idx_tracks_genre (genre)`, `idx_tracks_plays (plays_count DESC)`.

#### 4.3.5. `playlists` — плейлисты

| Колонка | Тип | Ограничения |
|---|---|---|
| id | BIGSERIAL | PK |
| user_id | BIGINT | NOT NULL, FK → users(id) ON DELETE CASCADE |
| title | VARCHAR(200) | NOT NULL |
| description | TEXT | NULL |
| is_public | BOOLEAN | NOT NULL, DEFAULT false |
| created_at | TIMESTAMPTZ | NOT NULL, DEFAULT now() |

Индекс: `idx_playlists_user (user_id)`.

#### 4.3.6. `playlist_tracks` — состав плейлистов (M:M)

| Колонка | Тип | Ограничения |
|---|---|---|
| id | BIGSERIAL | PK |
| playlist_id | BIGINT | NOT NULL, FK → playlists(id) ON DELETE CASCADE |
| track_id | BIGINT | NOT NULL, FK → tracks(id) ON DELETE CASCADE |
| position | INT | NOT NULL, DEFAULT 0 (порядок в плейлисте; задаётся в момент добавления) |
| added_at | TIMESTAMPTZ | NOT NULL, DEFAULT now() |

Ограничение: `UNIQUE (playlist_id, track_id)`.

#### 4.3.7. `reviews` — отзывы/оценки треков

| Колонка | Тип | Ограничения |
|---|---|---|
| id | BIGSERIAL | PK |
| user_id | BIGINT | NOT NULL, FK → users(id) ON DELETE CASCADE |
| track_id | BIGINT | NOT NULL, FK → tracks(id) ON DELETE CASCADE |
| rating | INT | NOT NULL, CHECK BETWEEN 1 AND 5 |
| comment | TEXT | NULL |
| created_at | TIMESTAMPTZ | NOT NULL, DEFAULT now() |

Ограничение: `UNIQUE (user_id, track_id)` — один отзыв на трек от пользователя. Поведение при повторной отправке: **409 Conflict** (согласованно во всех клиентах; редактирование выполняется через `PUT /reviews/{id}`).

#### 4.3.8. `listening_history` — история прослушиваний

| Колонка | Тип | Ограничения |
|---|---|---|
| id | BIGSERIAL | PK |
| user_id | BIGINT | NOT NULL, FK → users(id) ON DELETE CASCADE |
| track_id | BIGINT | NOT NULL, FK → tracks(id) ON DELETE CASCADE |
| listened_at | TIMESTAMPTZ | NOT NULL, DEFAULT now() |

Индексы: `idx_history_user_time (user_id, listened_at DESC)`, `idx_history_track (track_id)`.

### 4.4. Правила ссылочной целостности (сводка)

| Связь | Поведение при удалении родителя |
|---|---|
| artist → albums | CASCADE |
| album → tracks | CASCADE |
| user → playlists | CASCADE |
| playlist → playlist_tracks | CASCADE |
| track → playlist_tracks | CASCADE |
| user/track → reviews | CASCADE |
| user/track → listening_history | CASCADE |

### 4.5. Тестовые данные (`V2__seed_data.sql`)

Обязательный объём:

- **2 пользователя**:
  - `admin` (role=ADMIN, email `admin@soundwave.local`, пароль `admin` — BCrypt-хэш);
  - `user` (role=USER, email `user@soundwave.local`, пароль `user` — BCrypt-хэш);
  - (опционально третий пользователь `demo2`).
- **5 исполнителей** — вымышленные нейтральные названия (например: «Неоновый Рассвет», «Vector», «Луна Парк»); **не использовать** реальные имена артистов.
- **8–10 альбомов**, распределённых по исполнителям.
- **не менее 40 треков**: у каждого `audio_url` — одна из 16 бесплатных демонстрационных ссылок SoundHelix (`https://www.soundhelix.com/examples/mp3/SoundHelix-Song-N.mp3`, N от 1 до 16 по кругу), `duration_seconds` в диапазоне 120–400.
- Обложки альбомов: `https://picsum.photos/seed/album-<id>/300/300` (или NULL — тогда UI рисует заглушку).
- **2–3 плейлиста** у пользователя `user` (один публичный, один личный), наполненные треками.
- **10+ отзывов** с рейтингами 1–5 от обоих пользователей.
- **20+ записей** в `listening_history` с разными датами за последние 30 дней (`now() - interval 'N days'`).
- Пароли в сиде — только BCrypt-хэши от `admin` и `user` (допустимо захардкодить заранее вычисленные корректные хэши).

---

## 5. Backend (Spring Boot, REST API)

### 5.1. Основные требования

- Java 21, Spring Boot 3.5.x, Gradle (Kotlin DSL), Gradle wrapper в репозитории.
- Зависимости: `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `spring-boot-starter-security`, `spring-boot-starter-validation`, `flyway-core`, `flyway-database-postgresql` (для Flyway 10+), `org.postgresql:postgresql`, `io.jsonwebtoken:jjwt-api/impl/jackson` (0.12.x), `org.springdoc:springdoc-openapi-starter-webmvc-ui` (2.x), `spring-boot-starter-test` (тесты). Опционально: `spring-boot-starter-actuator` (эндпоинт `/actuator/health` для проверки «живости» API), Testcontainers.
- Порт: **8080**. База: `jdbc:postgresql://localhost:5432/soundwave`.
- Настройки БД и JWT-секрета задавать через переменные окружения с дефолтами для локальной разработки (`application.yml` + `${DB_URL:jdbc:...}` и т.п.).
- Все ответы — JSON, `camelCase`, даты в ISO-8601 в **UTC** (окончание `Z`).
- CORS нужен **только для веб-клиента**: разрешить `http://localhost:8081`. Desktop-клиент ходит в API из Python-процесса, CORS для него не применяется и настраивать ничего не нужно.

### 5.2. Структура пакетов

```
com.soundwave.backend
├── SoundwaveApplication.java
├── config/          # SecurityConfig, OpenApiConfig, CorsConfig
├── controller/      # REST-контроллеры (тонкие, вся логика в сервисах)
├── service/         # интерфейсы + impl/ (бизнес-логика, транзакции)
├── repository/      # Spring Data JPA репозитории
├── entity/          # JPA-сущности
├── dto/             # request/ и response/ DTO + common/PageResponse
├── mapper/          # мапперы entity ↔ dto (вручную или MapStruct)
├── exception/       # NotFoundException, ConflictException, GlobalExceptionHandler
└── security/        # JwtService, JwtAuthenticationFilter, SecurityUser
```

### 5.3. Сущности и мапперы

- JPA-сущности соответствуют таблицам из раздела 4. Связи: `@ManyToOne`/`@OneToMany` с явными `@JoinColumn`, `FetchType.LAZY` для коллекций.
- Наружу (в DTO) сущности **не отдаются никогда**. Все ответы — DTO.
- DTO-классы — records (Java 21) или простые классы с Lombok.
- Для пагинации использовать Spring Data `Pageable` и оборачивать результат в собственный `PageResponse<T>` (формат — см. 8.3).
- Поле `users.updated_at` обновлять при каждом изменении профиля (`@PreUpdate` или явно в сервисе).

### 5.4. REST API — полный перечень эндпоинтов

Базовый префикс всех эндпоинтов: **`/api/v1`**.

#### Аутентификация

| Метод | Путь | Доступ | Описание |
|---|---|---|---|
| POST | `/auth/register` | публичный | Регистрация. Тело: `{username, email, password, displayName?}`. Ответ 201: `{token, user}`. Ошибки: 400 (валидация), 409 (username/email занят) |
| POST | `/auth/login` | публичный | Вход. Тело: `{login, password}` (login — username или email). Ответ 200: `{token, user}`. Ошибка 401 при неверных данных |
| GET | `/auth/me` | USER | Текущий пользователь по JWT |

#### Пользователи

| Метод | Путь | Доступ | Описание |
|---|---|---|---|
| GET | `/users/{id}` | аутентифицированный | Публичный профиль пользователя (id, username, displayName, avatarUrl, дата регистрации; **без** email — роль показывать только «своему» владельцу и админу) |
| PUT | `/users/me` | USER | Обновить свой профиль: `displayName`, `avatarUrl` |
| GET | `/users` | ADMIN | Список пользователей с пагинацией |
| PATCH | `/users/{id}/role` | ADMIN | Смена роли `{role: "USER"|"ADMIN"}` |

#### Исполнители

| Метод | Путь | Доступ | Описание |
|---|---|---|---|
| GET | `/artists` | публичный | Список с пагинацией; параметры: `search` (по name, ILIKE), `page`, `size`, `sort` (name, created_at) |
| GET | `/artists/{id}` | публичный | Детали исполнителя + список альбомов (обычный массив без пагинации) |
| POST | `/artists` | ADMIN | Создать `{name, biography?, country?, avatarUrl?}` |
| PUT | `/artists/{id}` | ADMIN | Обновить |
| DELETE | `/artists/{id}` | ADMIN | Удалить (каскадно удалит альбомы и треки) |

#### Альбомы

| Метод | Путь | Доступ | Описание |
|---|---|---|---|
| GET | `/albums` | публичный | Список с пагинацией; параметры: `search`, `artistId`, `page`, `size`, `sort` (title, release_date) |
| GET | `/albums/{id}` | публичный | Детали + треки альбома (обычный массив, отсортирован по track_number) |
| POST | `/albums` | ADMIN | `{title, artistId, releaseDate?, coverUrl?}` |
| PUT | `/albums/{id}` | ADMIN | Обновить |
| DELETE | `/albums/{id}` | ADMIN | Удалить |

#### Треки

| Метод | Путь | Доступ | Описание |
|---|---|---|---|
| GET | `/tracks` | публичный | Список с пагинацией; параметры: `search`, `genre`, `albumId`, `artistId`, `page`, `size`, `sort` (title, plays_count, duration_seconds). В ответе у трека — вложенный объект альбома (id, title, coverUrl) и исполнителя (id, name) |
| GET | `/tracks/{id}` | публичный | Детали трека + средний рейтинг и число отзывов |
| GET | `/tracks/top` | публичный | Топ-20 треков по `plays_count` (для главной страницы; обычный массив без пагинации) |
| POST | `/tracks/{id}/play` | USER | Зафиксировать прослушивание: создать запись в `listening_history` и инкрементировать `tracks.plays_count`. Ответ **204 No Content**. Вызывать клиентом при нажатии «Играть» |
| POST | `/tracks` | ADMIN | `{title, albumId, trackNumber?, genre?, durationSeconds, audioUrl}` |
| PUT | `/tracks/{id}` | ADMIN | Обновить |
| DELETE | `/tracks/{id}` | ADMIN | Удалить |

#### Плейлисты

| Метод | Путь | Доступ | Описание |
|---|---|---|---|
| GET | `/playlists` | аутентифицированный | Список с пагинацией; параметры: `mine` (bool, только свои), `search`. По умолчанию: свои + чужие публичные |
| POST | `/playlists` | USER | `{title, description?, isPublic?}`. Ответ 201 с созданным плейлистом |
| GET | `/playlists/{id}` | аутентифицированный | Детали + треки (в порядке position). Виден: владельцу, либо всем, если `isPublic=true`. Иначе 403 (виден, но закрыт) / 404 (не существует) |
| PUT | `/playlists/{id}` | владелец | Обновить title/description/isPublic |
| DELETE | `/playlists/{id}` | владелец | Удалить. Ответ 204 |
| POST | `/playlists/{id}/tracks/{trackId}` | владелец | Добавить трек (позиция — в конец). Дубликат → 409. Ответ 204; клиент после операции перезагружает список треков |
| DELETE | `/playlists/{id}/tracks/{trackId}` | владелец | Убрать трек. Нет в плейлисте → 404. Ответ 204 |

#### Отзывы

| Метод | Путь | Доступ | Описание |
|---|---|---|---|
| GET | `/tracks/{trackId}/reviews` | публичный | Пагинация, сортировка по created_at DESC. В каждом отзыве — автор (id, username/displayName) |
| POST | `/tracks/{trackId}/reviews` | USER | `{rating, comment?}`. Если отзыв уже есть → 409 (см. 4.3.7) |
| PUT | `/reviews/{id}` | владелец | Обновить `{rating, comment?}` |
| DELETE | `/reviews/{id}` | владелец или ADMIN | Удалить. Ответ 204 |

#### История прослушиваний

| Метод | Путь | Доступ | Описание |
|---|---|---|---|
| GET | `/users/me/history` | USER | Пагинация, сортировка по listened_at DESC. В записи — трек + альбом + исполнитель + время прослушивания |

### 5.5. Примеры контрактов (обязательны к реализации в таком виде)

**POST `/api/v1/auth/login` — запрос:**

```json
{ "login": "user", "password": "user" }
```

**Ответ 200:**

```json
{
  "token": "eyJhbGciOiJIUzI1NiIs...",
  "user": {
    "id": 2,
    "username": "user",
    "email": "user@soundwave.local",
    "displayName": "Пользователь",
    "avatarUrl": null,
    "role": "USER",
    "createdAt": "2026-12-01T10:00:00Z"
  }
}
```

**GET `/api/v1/tracks/1` — ответ 200:**

```json
{
  "id": 1,
  "title": "SoundHelix Song 1",
  "trackNumber": 1,
  "genre": "ELECTRONIC",
  "durationSeconds": 258,
  "audioUrl": "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
  "playsCount": 42,
  "album": { "id": 1, "title": "First Steps", "coverUrl": "https://picsum.photos/seed/album-1/300/300" },
  "artist": { "id": 1, "name": "Неоновый Рассвет" },
  "averageRating": 4.5,
  "reviewsCount": 2
}
```

**GET `/api/v1/playlists/1` — ответ 200 (фрагмент):**

```json
{
  "id": 1,
  "title": "Ночной драйв",
  "description": "Для долгих поездок",
  "isPublic": true,
  "owner": { "id": 2, "username": "user", "displayName": "Пользователь" },
  "tracks": [
    {
      "id": 7,
      "title": "SoundHelix Song 7",
      "durationSeconds": 301,
      "audioUrl": "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-7.mp3",
      "position": 0,
      "album": { "id": 3, "title": "City Lights", "coverUrl": "https://picsum.photos/seed/album-3/300/300" },
      "artist": { "id": 2, "name": "Vector" }
    }
  ]
}
```

**POST `/api/v1/tracks/1/reviews` — запрос:**

```json
{ "rating": 5, "comment": "Отличный трек!" }
```

### 5.6. Валидация

- Все входные DTO — с аннотациями Bean Validation (`@NotBlank`, `@Size`, `@Email`, `@Min`, `@Max`, `@Positive` и т.д.).
- Пароль при регистрации/входе: минимум 4 символа (учебный проект), не более 72 (лимит BCrypt).
- `username`: 3–50 символов, только латиница/цифры/`_`.
- Ошибка валидации → 400 в формате из раздела 8.4 с перечнем ошибок по полям.

### 5.7. Обработка ошибок

- Единый `@RestControllerAdvice` (`GlobalExceptionHandler`).
- Кастомные исключения: `NotFoundException` (404), `ConflictException` (409), `AccessDeniedException` → 403, валидация → 400, аутентификация → 401.
- Обязательно обработать также:
  - `MethodArgumentNotValidException` → 400 с заполненным `fieldErrors` (см. 8.4);
  - `HttpMessageNotReadableException` (некорректный JSON) → 400 с общим сообщением;
  - прочие необработанные исключения → 500 с общим сообщением без деталей.
- Формат ошибки — см. раздел 8.4.
- Наружу не отдавать stack trace и сообщения SQL.

### 5.8. Безопасность (Spring Security + JWT)

- Пароли — `BCryptPasswordEncoder`.
- JWT (JJWT 0.12.x): HS256, секрет из env `JWT_SECRET` (дефолт только для dev), срок жизни 24 часа (переменная `JWT_EXPIRATION_HOURS`). Claims: `sub` = id пользователя, `role`, `username`.
- `JwtAuthenticationFilter` — один раз на запрос, читает заголовок `Authorization: Bearer <token>`, кладёт пользователя в `SecurityContext`.
- Матрица доступа:
  - публичные: `/auth/register`, `/auth/login`, GET-каталог (`/artists`, `/albums`, `/tracks`, `/tracks/top`, GET отзывов к трекам);
  - аутентифицированные (USER): `/tracks/{id}/play`, плейлисты (свои), `/users/me/history`, `/auth/me`, создание отзывов, редактирование профиля;
  - ADMIN: CRUD каталога, `/users` (список), смена роли.
- Spring Security 6+: конфигурация через бин `SecurityFilterChain` с lambda-DSL, CSRF отключить (stateless API), session policy — STATELESS.
- Ошибки 401/403 отдавать в том же JSON-формате, что и остальные ошибки.

### 5.9. OpenAPI

- Подключить springdoc-openapi; Swagger UI доступен на `/swagger-ui.html`.
- Аннотации `@Operation`, `@ApiResponse` хотя бы для ключевых эндпоинтов (auth, tracks, playlists).

### 5.10. Тестирование backend

Минимум:

- Юнит-тесты сервисов (Mockito): как минимум для `AuthService`, `TrackService`, `PlaylistService`, `ReviewService` (позитив + негативные сценарии: не найден, чужой плейлист, дубликат отзыва).
- Интеграционные тесты контроллеров: минимум 1 тест на каждый контроллер через `@SpringBootTest` + `MockMvc` с Testcontainers (предпочтительно) либо, если Docker недоступен, с H2 в режиме PostgreSQL.
- `./gradlew test` должен проходить зелёным.

---

## 6. Web-клиент (Vaadin)

### 6.1. Основные требования

- Отдельное Spring Boot-приложение с Vaadin 24.x, Gradle (Kotlin DSL), Java 21, Gradle wrapper в репозитории.
- Порт: **8081** (`server.port=8081`).
- Base URL API — из переменной окружения/свойства `SOUNDWAVE_API_URL` с дефолтом `http://localhost:8080`.
- HTTP-вызовы к API — через общий сервис-клиент (`ApiClient`) на `RestClient` (Spring) или `java.net.http.HttpClient` + Jackson. Никаких прямых обращений к БД из веб-клиента.
- Токен хранить в `VaadinSession` (после логина). Во все запросы добавлять заголовок `Authorization: Bearer <token>`. При 401 — разлогинить и перенаправить на `/login`.

### 6.2. Структура пакетов

```
com.soundwave.web
├── Application.java
├── config/          # ApiConfig (bean ApiClient), свойства
├── api/             # ApiClient + DTO-записи для ответов API
├── security/        # AuthService: login/register/logout, хранение токена в сессии, доступ к текущему пользователю
├── layouts/         # MainLayout (AppShellLayout: NavigationRail + контент + PlayerBar внизу)
├── views/           # маршруты (@Route, @PermitAll / @RolesAllowed)
└── components/      # переиспользуемые компоненты: TrackGrid, PlayerBar, Pagination, ReviewSection
```

### 6.3. Страницы (маршруты)

| Маршрут | View | Описание |
|---|---|---|
| `/login` | LoginView | Форма входа (логин/пароль), ссылка на регистрацию. Публичный |
| `/register` | RegisterView | Форма регистрации (username, email, пароль, отображаемое имя). Публичный |
| `/` | HomeView | Главная: блок «Топ-20 треков» (GET /tracks/top), «Новые альбомы», «Популярные исполнители». Доступна без авторизации (каталог публичный); кнопки «Играть» работают только для залогиненных пользователей |
| `/tracks` | TracksView | Каталог треков: Grid со списком, поиск по названию, фильтр по жанру, пагинация, кнопки «Играть» и «В плейлист» |
| `/albums` | AlbumsView | Список альбомов: поиск, фильтр по исполнителю, пагинация, обложки |
| `/albums/{id}` | AlbumView | Альбом: обложка, название, исполнитель, год, список треков |
| `/artists` | ArtistsView | Список исполнителей с поиском |
| `/artists/{id}` | ArtistView | Исполнитель: биография, страна, список альбомов |
| `/playlists` | PlaylistsView | Мои плейлисты + публичные; создание плейлиста (диалог) |
| `/playlists/{id}` | PlaylistView | Плейлист: список треков, «Играть всё», добавление трека (диалог поиска по каталогу), удаление трека (для владельца), редактирование |
| `/profile` | ProfileView | Профиль: данные пользователя, редактирование displayName/avatarUrl, кнопка «Выйти» |
| `/history` | HistoryView | История прослушиваний с пагинацией |
| `/admin` | AdminView | Только для ADMIN: вкладки «Исполнители», «Альбомы», «Треки», «Пользователи» с CRUD-диалогами |

Требования к views:

- Неаутентифицированный пользователь при переходе на защищённый маршрут → редирект на `/login` (реализовать через `BeforeEnterListener`).
- `AdminView` — только роль ADMIN (иначе редирект на `/` и уведомление).
- Все списки с пагинацией использовать компонент `Pagination` или Vaadin `Grid` с ленивой загрузкой через API.
- Ошибки API показывать через `Notification` (уведомления), не ронять интерфейс.
- В `MainLayout` — имя текущего пользователя и кнопка «Выйти» (очистить сессию, редирект на `/login`).

### 6.4. Аудиоплеер

- В `MainLayout` — нижняя панель `PlayerBar` (компонент): название трека, исполнитель, обложка (если есть), play/pause, прогресс, громкость.
- Воспроизведение — компонент Vaadin `Audio` (или `<audio>` через `BrowserElement`), источник — `audioUrl` трека.
- Состояние «сейчас играет» хранить в session-scoped бине (`PlayerState`), чтобы оно сохранялось при переходах между страницами.
- При нажатии «Играть» обязательно отправлять `POST /api/v1/tracks/{id}/play` (не блокируя UI).
- Очередь: при «Играть альбом/плейлист» — очередь треков, автопереход к следующему по окончании (`on_finished`).

### 6.5. UI/UX

- Тема — тёмная (Spotify-подобная): тёмный фон, акцентный цвет (например, зелёный/фиолетовый), скруглённые карточки.
- Адаптивность: корректная работа при ширине от 1024px и выше (десктопный сценарий).
- Все надписи — на русском языке.
- Пустые состояния: «Ничего не найдено», «Пока нет прослушиваний» и т.п.

---

## 7. Desktop-клиент (Python + Flet, MVC)

### 7.1. Архитектура MVC (обязательна)

Клиент строится по классической MVC:

- **Model (`src/models/`)** — чистые data-классы предметной области (`User`, `Artist`, `Album`, `Track`, `Playlist`, `PlaylistTrack`, `Review`, `HistoryItem`, `Page`), не знающие ни про Flet, ни про HTTP. Плюс `Session` — текущий пользователь и токен.
- **View (`src/views/`)** — только построение и отрисовка UI на Flet-контролах. View **не** делает HTTP-запросов и **не** содержит бизнес-логики. View получает данные от контроллера и отдаёт события (колбэки) контроллеру.
- **Controller (`src/controllers/`)** — связывает Model и View: вызывает API-клиент, обновляет модели, перерисовывает/переключает view. Каждый контроллер отвечает за свою область (auth, catalog, playlists, player, profile).
- **API-клиент (`src/api/`)** — тонкая обёртка над HTTP на `httpx`: базовый URL, токен в заголовках, сериализация/десериализация JSON в модели. Ошибки HTTP преобразовывать в доменные исключения (`ApiError`, `AuthError`, `NotFoundError`).
- **`src/config.py`** — константы: `API_BASE_URL` (из env `SOUNDWAVE_API_URL`, дефолт `http://localhost:8080`), размеры страниц, пути.
- **`src/utils/`** — форматтеры (длительность `мм:сс`, дата, жанр на русский).

Запрещено: импортировать `flet` внутри models/controllers/api; делать HTTP-вызовы внутри views.

### 7.2. Структура файлов

```
desktop-client/
├── main.py                  # точка входа: ft.run(main), инициализация контроллеров
├── requirements.txt         # flet, flet-audio, httpx (с закреплёнными версиями)
├── README.md                # как запустить
└── src/
    ├── config.py
    ├── models/
    │   ├── __init__.py
    │   ├── user.py
    │   ├── catalog.py       # Artist, Album, Track, Genre
    │   ├── playlist.py      # Playlist, PlaylistTrack
    │   ├── review.py
    │   ├── history.py
    │   └── session.py       # Session: токен, текущий пользователь
    ├── api/
    │   ├── __init__.py
    │   ├── client.py        # ApiClient: GET/POST/PUT/DELETE/PATCH + auth-заголовки
    │   └── exceptions.py
    ├── controllers/
    │   ├── __init__.py
    │   ├── app_controller.py    # корневой: навигация, инициализация
    │   ├── auth_controller.py
    │   ├── catalog_controller.py
    │   ├── playlist_controller.py
    │   ├── player_controller.py
    │   └── profile_controller.py
    ├── views/
    │   ├── __init__.py
    │   ├── login_view.py
    │   ├── register_view.py
    │   ├── main_scaffold.py     # NavigationRail + контейнер контента + панель плеера
    │   ├── home_view.py
    │   ├── tracks_view.py
    │   ├── album_view.py
    │   ├── artist_view.py
    │   ├── playlists_view.py
    │   ├── playlist_view.py
    │   ├── profile_view.py
    │   ├── history_view.py
    │   └── components/          # track_list, pagination, player_bar
    └── utils/
        ├── __init__.py
        └── format.py
```

### 7.3. Экраны (обязательный набор)

1. **Экран входа** — логин/пароль, ссылка «Регистрация».
2. **Экран регистрации** — username, email, пароль, отображаемое имя.
3. **Главный каркас** — `NavigationRail` (или боковое меню) с разделами: Главная, Треки, Альбомы, Исполнители, Плейлисты, История, Профиль; снизу — панель плеера.
4. **Главная** — топ-треков (кнопка «Играть» у каждого).
5. **Треки** — список с поиском, фильтром по жанру, пагинацией; кнопка «Играть».
6. **Альбом / Альбомы** — список альбомов и страница альбома со списком треков.
7. **Исполнитель / Исполнители** — список и страница исполнителя с альбомами.
8. **Плейлисты** — список своих/публичных, создание; страница плейлиста: треки, «Играть всё», добавление трека (диалог поиска), удаление трека.
9. **Профиль** — данные пользователя, редактирование имени/аватара, выход.
10. **История** — последние прослушивания с пагинацией.

### 7.4. Плеер в desktop-клиенте

Реализовать на официальном расширении **`flet-audio`** (пакет `flet-audio`, импорт `flet_audio as fta`; сервис `fta.Audio` на основе Flutter audioplayers; поддерживается на Windows; `src` принимает URL напрямую).

- Кнопка «Играть» у трека:
  1. отправить `POST /api/v1/tracks/{id}/play` (в фоне, не блокируя отрисовку UI);
  2. начать воспроизведение `audioUrl` текущего трека.
- Один экземпляр `fta.Audio` на приложение; создавать в `player_controller.py`, добавлять через `page.services.append(audio)` и **обязательно держать живую ссылку** в контроллере (Flet удаляет сервисы без Python-ссылок, и воспроизведение останавливается).
- Используемые возможности API:
  - `src` — URL трека; `play()` / `pause()` / `resume()` / `release()`; `seek()`;
  - события: `on_position_change` (срабатывает каждую секунду при воспроизведении — использовать для прогресс-бара), `on_state_change` (состояние плеера), `on_loaded` (скрыть индикатор загрузки), `on_duration_change`;
  - методы `get_current_position()` / `get_duration()` — при необходимости.
- Состояния в панели плеера: «загрузка», «играет», «пауза», «остановлено».
- Очередь для «Играть альбом/плейлист»: `player_controller` хранит список треков и текущий индекс; при переходе состояния в «завершено» (`on_state_change`) переключаться на следующий трек очереди.
- Если звук недоступен в окружении (ошибка инициализации аудио) — показать уведомление и не ронять приложение.
- Примечание для Linux (необязательно для Windows-разработки): требуется полный desktop-клиент и GStreamer — отразить в README.

### 7.5. Технические требования

- Python ≥ 3.11. Зависимости зафиксировать в `requirements.txt` с закреплёнными версиями: `flet`, `flet-audio`, `httpx`.
- Запуск: `python main.py` (внутри `ft.run(main)`) или `flet run main.py` — выбрать рабочий вариант и зафиксировать его в README.
- Окно приложения: размер по умолчанию 1280×800, тёмная тема (`ft.ThemeMode.DARK`).
- Все HTTP-вызовы с таймаутом (например, 10 с); ошибки сети показывать через `ft.SnackBar`/диалог, приложение не должно падать.
- Токен хранить в `Session` (в памяти процесса). При 401 — сбросить сессию и показать экран входа.
- Долгие запросы (загрузка списков) не должны блокировать отрисовку: показывать `ft.ProgressRing` во время загрузки.
- Код — по PEP 8, type hints во всех публичных функциях, docstring у модулей.

---

## 8. Общие соглашения API (для всех клиентов)

### 8.1. Базовый URL и версионирование

- Все эндпоинты под `/api/v1`. Версионирование в пути обязательно.
- Content-Type: `application/json; charset=utf-8`.
- Успешные DELETE-операции возвращают **204 No Content** без тела ответа.
- Список жанров (`POP, ROCK, HIP_HOP, ELECTRONIC, JAZZ, CLASSICAL, EDM, FOLK, OTHER`) захардкожен в клиентах; отображается на русском через общий маппер (например, `POP` → «Поп», `HIP_HOP` → «Хип-хоп» и т.д.).

### 8.2. Аутентификация

- Заголовок: `Authorization: Bearer <JWT>` на всех защищённых запросах.
- Токен выдаётся на `/auth/login` и `/auth/register`, живёт 24 часа.

### 8.3. Формат пагинированных ответов

Списочные эндпоинты с пагинацией (каталоги, плейлисты, отзывы, история, пользователи) возвращают конверт `PageResponse`:

```json
{
  "content": [ /* массив элементов */ ],
  "page": 0,
  "size": 20,
  "totalElements": 135,
  "totalPages": 7
}
```

Параметры запроса: `page` (нумерация с 0), `size` (по умолчанию 20, максимум 100), `sort` в формате `поле,asc` или `поле,desc` (допустимые поля сортировки указаны для каждого эндпоинта в разделе 5.4).

Исключения (возвращают обычный JSON-массив без пагинации): `/tracks/top`, вложенные списки в детальных ответах (треки альбома, альбомы исполнителя, треки плейлиста).

### 8.4. Формат ошибок

```json
{
  "timestamp": "2026-12-08T12:00:00Z",
  "status": 404,
  "error": "Not Found",
  "message": "Трек с id=42 не найден",
  "path": "/api/v1/tracks/42"
}
```

Для ошибок валидации (400) дополнительно поле:

```json
{ "fieldErrors": { "email": "некорректный email", "password": "минимум 4 символа" } }
```

### 8.5. Коды ошибок

| Ситуация | Код |
|---|---|
| Валидация входных данных, некорректный JSON | 400 |
| Не аутентифицирован / неверный токен | 401 |
| Нет прав (чужой плейлист, не-ADMIN) | 403 |
| Не найдено | 404 |
| Конфликт (дубликат username/email, повторный отзыв, дубль трека в плейлисте) | 409 |
| Прочие ошибки сервера | 500 |

---

## 9. Нефункциональные требования

1. **Производительность:** ответ списочных эндпоинтов на тестовых данных ≤ 500 мс; пагинация обязательна везде, где список может быть большим.
2. **Безопасность:** пароли только BCrypt; секреты не коммитить (env + `.env.example`); дефолтное значение JWT-секрета допустимо только для dev; SQL-инъекции исключены (только JPA/параметризованные запросы).
3. **Надёжность:** ни один клиент не должен падать при 4xx/5xx от API — только показывать ошибку.
4. **Логи:** backend логирует через SLF4J на уровне INFO; не логировать пароли/токены.
5. **Качество кода:**
   - Java: единый стиль, без «магических строк» (значения в константы), контроллеры тонкие;
   - Python: PEP 8, type hints, разделение слоёв MVC строго;
   - в каждом из трёх проектов — свой `README.md` с описанием запуска; в корне — общий `README.md`.
6. **Воспроизводимость:** весь проект должен запускаться по инструкции из корневого README на Windows-машине с Docker и JDK 21 / Python 3.11+.

---

## 10. Развёртывание и запуск

### 10.1. `docker-compose.yml` (корень репозитория)

Сервис `postgres`:

- образ `postgres:16-alpine`;
- порт `5432:5432`;
- env: `POSTGRES_DB=soundwave`, `POSTGRES_USER=soundwave`, `POSTGRES_PASSWORD=soundwave` (значения читать из `.env`);
- volume для данных `soundwave_pgdata`;
- healthcheck `pg_isready`.

### 10.2. `.env.example`

```
DB_URL=jdbc:postgresql://localhost:5432/soundwave
DB_USERNAME=soundwave
DB_PASSWORD=soundwave
JWT_SECRET=change-me-in-production
JWT_EXPIRATION_HOURS=24
SOUNDWAVE_API_URL=http://localhost:8080
```

### 10.3. Порты

| Компонент | Порт |
|---|---|
| PostgreSQL | 5432 |
| Backend API | 8080 |
| Web-клиент (Vaadin) | 8081 |
| Desktop-клиент | без порта (окно приложения) |

### 10.4. Порядок запуска (отразить в корневом README.md)

1. `docker compose up -d` — поднять БД.
2. `cd backend && ./gradlew bootRun` — API на :8080 (Flyway сам применит миграции и сид).
3. `cd web-client && ./gradlew bootRun` — веб на :8081.
4. `cd desktop-client` — создать и активировать виртуальное окружение (`python -m venv .venv`), затем `pip install -r requirements.txt` и `python main.py`.
5. Проверка: вход как `user`/`user` в обоих клиентах; вход как `admin`/`admin` для проверки admin-раздела.
6. Демо-доступы обязательно указать в корневом README.

---

## 11. Критерии приёмки (Definition of Done)

### Backend

- [ ] `./gradlew build` проходит без ошибок; `./gradlew test` — зелёный.
- [ ] Flyway-миграции V1/V2 применяются на чистой БД; `ddl-auto=validate` не ругается.
- [ ] Все эндпоинты из раздела 5.4 реализованы и отвечают в согласованных форматах.
- [ ] Регистрация/логин выдают рабочий JWT; защищённые эндпоинты без токена отдают 401 в JSON-формате.
- [ ] ADMIN-CRUD работает; USER не может редактировать чужие плейлисты.
- [ ] `POST /tracks/{id}/play` создаёт запись истории и инкрементирует `plays_count`.
- [ ] Swagger UI доступен и содержит все эндпоинты.

### Web-клиент

- [ ] Запускается на :8081, логин/регистрация работают через API.
- [ ] Все страницы из раздела 6.3 доступны и загружают данные из API.
- [ ] Плеер воспроизводит трек по `audioUrl`, «Играть» шлёт `POST /play`, очередь работает.
- [ ] Плейлисты: создание, добавление/удаление треков, редактирование.
- [ ] Admin-раздел доступен только ADMIN и позволяет CRUD каталога.
- [ ] Ошибки API отображаются уведомлениями, интерфейс не падает.

### Desktop-клиент

- [ ] `python main.py` запускает окно приложения; логин/регистрация работают.
- [ ] Все экраны из раздела 7.3 реализованы.
- [ ] MVC-границы соблюдены (views не делают HTTP; models не зависят от Flet).
- [ ] «Играть» шлёт `POST /play`; воспроизведение через `flet-audio` (play/pause/очередь), UI не блокируется.
- [ ] Ошибки сети/API показываются пользователю, приложение не падает.

### Интеграция

- [ ] Оба клиента одновременно работают с одним backend и одной БД.
- [ ] Корневой README описывает запуск всех компонентов и содержит демо-доступы; `.env.example` заполнен.
- [ ] Сид-данные достаточны для демонстрации всех сценариев.

---

## 12. План реализации (этапы)

Выполнять последовательно; каждый этап — проверенный результат:

1. **Инфраструктура:** `docker-compose.yml`, `.env.example`, `.gitignore`, скелеты трёх проектов (для Java-проектов — с Gradle wrapper).
2. **БД:** миграция V1 (8 таблиц, индексы, ограничения) + V2 (сид-данные).
3. **Backend-фундамент:** build.gradle.kts, application.yml, сущности, репозитории, GlobalExceptionHandler, PageResponse.
4. **Backend-безопасность:** SecurityConfig, JWT, register/login/me.
5. **Backend-каталог:** artists, albums, tracks (+ /play, /top).
6. **Backend-пользовательская функциональность:** playlists, reviews, history, профиль, admin-эндпоинты.
7. **Backend-тесты + Swagger.** Сборка зелёная.
8. **Web-клиент:** ApiClient, AuthService, MainLayout, login/register.
9. **Web-клиент:** каталог (главная, треки, альбомы, исполнители) + плеер.
10. **Web-клиент:** плейлисты, профиль, история, admin.
11. **Desktop-клиент:** каркас MVC, ApiClient, модели, логин/регистрация.
12. **Desktop-клиент:** каталог, плейлисты, история, профиль, плеер (flet-audio).
13. **Финал:** интеграционная проверка по чек-листу раздела 11, README всех уровней.

---

## 13. Приложение A. Подсказки к тестовым данным

- Жанры распределить равномерно: POP, ROCK, HIP_HOP, ELECTRONIC, JAZZ, CLASSICAL, EDM, FOLK.
- У 5–10 треков проставить `plays_count` 10–500, чтобы «Топ» выглядел осмысленно.
- Имена исполнителей и альбомов — вымышленные на русском/английском (не использовать реальные имена артистов).
- Все `audio_url` — из диапазона SoundHelix-Song-1..16.

## 14. Приложение B. Принципы работы агента

- Не менять структуру ТЗ без явной причины; любые отклонения фиксировать в README модуля.
- Если поведение фичи описано в ТЗ неоднозначно — выбирать простейшую корректную реализацию и документировать её в README.
- Коммитить часто, поэтапно (если git доступен); иначе — не оставлять проект в нерабочем состоянии.
- Перед завершением каждого этапа прогонять компиляцию/тесты этого этапа.

---

*Конец ТЗ. Документ готов к передаче на реализацию.*
