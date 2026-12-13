package com.soundwave.backend.controller;

import com.soundwave.backend.exception.InvalidFileException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.Set;

/**
 * Прокси внешних аудиоссылок ({@code GET /api/v1/files/proxy?url=...}).
 *
 * Элемент {@code <audio>} в браузере стримит внешние файлы через собственный
 * сетевой стек, и на некоторых сетях это зависит от конкретного соединения:
 * часть треков «запускается», часть зависает на загрузке (в desktop-плеере,
 * который использует другой HTTP-стек, при этом играют все). Чтобы веб-клиент
 * воспроизводил внешние файлы так же стабильно, их URL разрешаются через этот
 * эндпоинт: браузер качает медиа с backend (localhost), а backend забирает его
 * у исходного хоста по чистому соединению HTTP/1.1.
 *
 * Диапазонные запросы ({@code Range}) прозрачно пробрасываются: стриминг и
 * перемотка в браузере продолжают работать как обычно.
 */
@RestController
@RequestMapping("/api/v1/files")
@Tag(name = "Файлы")
public class MediaProxyController {

    /** Общий клиент: HTTP/1.1, без редиректов, с таймаутом соединения. */
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    /** Hop-by-hop заголовки upstream нельзя копировать в ответ браузеру. */
    private static final Set<String> SKIP_RESPONSE_HEADERS = Set.of(
            "connection", "keep-alive", "transfer-encoding", "upgrade",
            "proxy-authenticate", "proxy-authorization");

    @GetMapping("/proxy")
    @Operation(summary = "Отдать внешний аудиофайл через backend (для веб-плеера)")
    public void proxy(@RequestParam("url") String url,
                      HttpServletRequest request,
                      HttpServletResponse response) throws IOException {
        URI target = validate(url);

        HttpRequest.Builder upstreamRequest = HttpRequest.newBuilder(target)
                .header("User-Agent", "SoundWave-web/1.0")
                .timeout(Duration.ofSeconds(15));
        String range = request.getHeader("Range");
        if (range != null && !range.isBlank()) {
            upstreamRequest.header("Range", range);
        }

        HttpResponse<InputStream> upstream;
        try {
            upstream = HTTP.send(upstreamRequest.GET().build(),
                    HttpResponse.BodyHandlers.ofInputStream());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            response.sendError(HttpServletResponse.SC_BAD_GATEWAY, "Запрос к источнику прерван");
            return;
        } catch (IOException e) {
            response.sendError(HttpServletResponse.SC_BAD_GATEWAY,
                    "Не удалось получить файл с " + target.getHost());
            return;
        }

        response.setStatus(upstream.statusCode());
        upstream.headers().map().forEach((name, values) -> {
            if (SKIP_RESPONSE_HEADERS.contains(name.toLowerCase(Locale.ROOT))) {
                return;
            }
            for (String value : values) {
                response.addHeader(name, value);
            }
        });
        response.setHeader("Accept-Ranges", "bytes");

        try (InputStream body = upstream.body()) {
            body.transferTo(response.getOutputStream());
        } catch (IOException e) {
            // Клиент отключился посреди стрима (закрыли трек/перешли по ссылке) —
            // штатная ситуация, ошибку не показываем
        }
    }

    /** Проверка URL: только http/https и только публичные адреса (защита от SSRF). */
    private URI validate(String url) {
        URI uri;
        try {
            uri = URI.create(url.trim());
        } catch (IllegalArgumentException e) {
            throw new InvalidFileException("Некорректный URL медиафайла");
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!scheme.equals("http") && !scheme.equals("https")) {
            throw new InvalidFileException("Прокси поддерживает только http/https URL");
        }
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new InvalidFileException("Некорректный URL медиафайла");
        }
        try {
            InetAddress address = InetAddress.getByName(host);
            if (address.isLoopbackAddress() || address.isSiteLocalAddress()
                    || address.isLinkLocalAddress() || address.isAnyLocalAddress()
                    || address.isMulticastAddress()) {
                throw new InvalidFileException("Прокси не разрешает запросы к приватным адресам");
            }
        } catch (UnknownHostException e) {
            throw new InvalidFileException("Не удалось разрешить хост " + host);
        }
        return uri;
    }
}