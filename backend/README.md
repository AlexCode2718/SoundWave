# SoundWave Backend

REST API music service SoundWave.

## Stack

- Java 17+, Spring Boot 3.5.x (Web, Data JPA, Security, Validation)
- PostgreSQL 16+ (local or via `docker compose` at the repository root)
- Gradle (Kotlin DSL), Gradle wrapper
- Flyway (migrations), JJWT (JWT authentication), springdoc-openapi (Swagger UI)
- JUnit 5 + Mockito + MockMvc (H2 for integration tests)

## Running

```bash
cd backend
./gradlew bootRun        # Windows: gradlew.bat bootRun
```

- Default port: **8080** (overridden by the `SERVER_PORT` environment variable).
- Database connection: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` (defaults are
  `jdbc:postgresql://localhost:5432/soundwave`, `soundwave`/`soundwave`).
  Variables can be kept in a `.env` file at the repository root — the backend
  reads it automatically (`spring.config.import`); environment variables take priority.
- Flyway автоматически применит `V1__create_tables.sql` (схема, 8 таблиц),
  `V2__seed_data.sql` (тестовые данные) и `V3__add_cover_urls.sql`
  (обложки треков и плейлистов).
- JWT: `JWT_SECRET` (default is for development only; if the secret is shorter
  than 32 characters, the key is derived from it via SHA-256), `JWT_EXPIRATION_HOURS` (24).

## API Entry Point

- Base: `/api/v1`
- Swagger UI: http://localhost:8080/swagger-ui.html
- API description: http://localhost:8080/v3/api-docs

## Structure

```
src/main/java/com/soundwave/backend/
├── config/       # SecurityConfig, OpenApiConfig
├── controller/   # REST controllers (thin)
├── service/      # business logic (interfaces + impl)
├── repository/   # Spring Data JPA
├── entity/       # JPA entities (8 tables)
├── dto/          # request/, response/, common/PageResponse
├── mapper/       # manual entity ↔ DTO mappers
├── exception/    # NotFoundException, ConflictException, GlobalExceptionHandler
├── security/     # JwtService, JwtAuthenticationFilter, SecurityUser
└── util/         # Sorts, Pages
```

## Tests

```bash
./gradlew test
```

Unit tests for services (Mockito) and integration tests for controllers
(MockMvc + H2). PostgreSQL is not required for integration tests.

## Demo Accounts (from seed)

| Login | Password | Role |
|---|---|---|
| `admin` | `admin` | ADMIN |
| `user` | `user` | USER |