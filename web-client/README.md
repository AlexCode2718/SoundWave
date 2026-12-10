# SoundWave Web Client

Web-клиент музыкального сервиса SoundWave на **Vaadin 24** (Java).

## Стек

- Java 17+, Vaadin **24.10.0** (Flow), Spring Boot 3.5.x
- Gradle (Kotlin DSL), Gradle wrapper
- HTTP-клиент: Spring `RestClient` + Jackson

Клиент не обращается к БД напрямую — все данные получает из backend API
(`/api/v1`) по HTTP. Токен JWT хранится в `VaadinSession`.

## Запуск

```bash
cd web-client
./gradlew bootRun
```

- Порт: **8081** (`server.port` в `application.properties`).
- Адрес API: переменная окружения `SOUNDWAVE_API_URL`
  (дефолт `http://localhost:8080`).

Первый запуск может быть медленным: Vaadin скачивает frontend-инструменты
(Node.js) и собирает dev-сервер.

## Демо-доступы

| Логин | Пароль | Роль |
|---|---|---|
| `user` | `user` | пользователь |
| `admin` | `admin` | администратор |