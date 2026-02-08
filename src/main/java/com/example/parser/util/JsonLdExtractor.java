package com.example.parser.util;

// Поиск цены и даты публикации в JSON-LD блоках страницы.
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class JsonLdExtractor {

    private static final Logger log = LoggerFactory.getLogger(JsonLdExtractor.class);
    private final ObjectMapper objectMapper;

    public JsonLdExtractor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public Optional<ParsedPrice> extractPrice(Document document) {
        for (Object node : readJsonLd(document)) {
            Optional<ParsedPrice> price = findPrice(node);
            if (price.isPresent()) {
                return price;
            }
        }
        return Optional.empty();
    }

    public Optional<LocalDateTime> extractDatePublished(Document document) {
        for (Object node : readJsonLd(document)) {
            Optional<LocalDateTime> datePublished = findDatePublished(node);
            if (datePublished.isPresent()) {
                return datePublished;
            }
        }
        return Optional.empty();
    }

    private List<Object> readJsonLd(Document document) {
        List<Object> parsed = new ArrayList<>();
        for (Element script : document.select("script[type=\"application/ld+json\"]")) {
            String json = script.data();
            if (json == null || json.isBlank()) {
                json = script.html();
            }
            if (json == null || json.isBlank()) {
                continue;
            }
            try {
                parsed.add(objectMapper.readValue(json, Object.class));
            } catch (JsonProcessingException ex) {
                log.debug("Пропущен некорректный JSON-LD: {}", ex.getMessage());
            }
        }
        return parsed;
    }

    private Optional<ParsedPrice> findPrice(Object node) {
        if (node instanceof List<?> list) {
            for (Object item : list) {
                Optional<ParsedPrice> price = findPrice(item);
                if (price.isPresent()) {
                    return price;
                }
            }
            return Optional.empty();
        }

        if (node instanceof Map<?, ?> map) {
            BigDecimal price = parseDecimal(asString(map.get("price")));
            if (price != null) {
                return Optional.of(new ParsedPrice(price, normalizeCurrency(asString(map.get("priceCurrency")))));
            }

            for (Object value : map.values()) {
                Optional<ParsedPrice> nested = findPrice(value);
                if (nested.isPresent()) {
                    return nested;
                }
            }
        }

        return Optional.empty();
    }

    private Optional<LocalDateTime> findDatePublished(Object node) {
        if (node instanceof List<?> list) {
            for (Object item : list) {
                Optional<LocalDateTime> date = findDatePublished(item);
                if (date.isPresent()) {
                    return date;
                }
            }
            return Optional.empty();
        }

        if (node instanceof Map<?, ?> map) {
            Optional<LocalDateTime> ownDate = DateParser.parseDateTime(asString(map.get("datePublished")));
            if (ownDate.isPresent()) {
                return ownDate;
            }

            for (Object value : map.values()) {
                Optional<LocalDateTime> nested = findDatePublished(value);
                if (nested.isPresent()) {
                    return nested;
                }
            }
        }

        return Optional.empty();
    }

    private String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private BigDecimal parseDecimal(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalized = raw
                .replace("\u00A0", "")
                .replace(" ", "")
                .replaceAll("[^\\d,\\.]", "");
        if (normalized.isBlank()) {
            return null;
        }

        if (normalized.contains(",") && normalized.contains(".")) {
            if (normalized.lastIndexOf(',') > normalized.lastIndexOf('.')) {
                normalized = normalized.replace(".", "").replace(",", ".");
            } else {
                normalized = normalized.replace(",", "");
            }
        } else if (normalized.contains(",")) {
            normalized = normalized.replace(",", ".");
        }

        try {
            return new BigDecimal(normalized);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String normalizeCurrency(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String value = raw.trim().toUpperCase();
        return switch (value) {
            case "$", "USD" -> "USD";
            case "в‚¬", "EUR" -> "EUR";
            case "в‚Ѕ", "RUB", "RUR", "Р РЈР‘", "Р РЈР‘." -> "RUB";
            default -> value;
        };
    }
}
