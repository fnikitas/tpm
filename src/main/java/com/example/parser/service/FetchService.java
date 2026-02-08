package com.example.parser.service;

// HTTP-загрузка HTML с ограничением параллелизма по домену.
import java.net.URI;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

@Service
public class FetchService {

    private final WebClient webClient;
    private final ConcurrentHashMap<String, Semaphore> domainSemaphores = new ConcurrentHashMap<>();

    public FetchService(WebClient webClient) {
        this.webClient = webClient;
    }

    public String fetchHtml(String url) {
        URI uri;
        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("Некорректный URL: " + url, ex);
        }

        String host = Optional.ofNullable(uri.getHost()).orElse("неизвестный-хост");
        Semaphore semaphore = domainSemaphores.computeIfAbsent(host, ignored -> new Semaphore(3));
        boolean acquired = false;

        try {
            semaphore.acquire();
            acquired = true;

            return webClient.get()
                    .uri(url)
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(20))
                    .blockOptional()
                    .orElseThrow(() -> new IllegalStateException("Пустое тело ответа для " + url));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Поток прерван при ожидании семафора для хоста: " + host, ex);
        } catch (WebClientResponseException ex) {
            throw new IllegalStateException("HTTP " + ex.getRawStatusCode() + " при загрузке: " + url, ex);
        } catch (WebClientRequestException ex) {
            throw new IllegalStateException("Ошибка HTTP-запроса для " + url + ": " + ex.getMessage(), ex);
        } finally {
            if (acquired) {
                semaphore.release();
            }
        }
    }
}
