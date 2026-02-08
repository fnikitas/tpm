package com.example.parser.util;

// Извлечение цены из JSON-LD, itemprop и regex fallback.
import java.math.BigDecimal;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;

@Component
public class PriceExtractor {

    private static final Pattern SYMBOL_BEFORE = Pattern.compile("([в‚¬$в‚Ѕ])\\s*([0-9][0-9\\s.,]{0,30})");
    private static final Pattern SYMBOL_AFTER = Pattern.compile("([0-9][0-9\\s.,]{0,30})\\s*([в‚¬$в‚Ѕ])");

    private final JsonLdExtractor jsonLdExtractor;

    public PriceExtractor(JsonLdExtractor jsonLdExtractor) {
        this.jsonLdExtractor = jsonLdExtractor;
    }

    public Optional<ParsedPrice> extract(Document document) {
        Optional<ParsedPrice> jsonLdPrice = jsonLdExtractor.extractPrice(document);
        if (jsonLdPrice.isPresent()) {
            return jsonLdPrice;
        }

        Optional<ParsedPrice> itempropPrice = extractFromItemprop(document);
        if (itempropPrice.isPresent()) {
            return itempropPrice;
        }

        return extractWithRegex(document.text());
    }

    private Optional<ParsedPrice> extractFromItemprop(Document document) {
        Elements priceElements = document.select("[itemprop=price]");
        for (Element priceElement : priceElements) {
            String raw = firstNotBlank(
                    priceElement.attr("content"),
                    priceElement.attr("value"),
                    priceElement.text()
            );

            BigDecimal price = parseDecimal(raw);
            if (price == null) {
                continue;
            }

            String currency = null;
            Element currencyElement = priceElement.parent() != null
                    ? priceElement.parent().selectFirst("[itemprop=priceCurrency]")
                    : null;
            if (currencyElement == null) {
                currencyElement = document.selectFirst("[itemprop=priceCurrency]");
            }
            if (currencyElement != null) {
                currency = normalizeCurrency(firstNotBlank(currencyElement.attr("content"), currencyElement.text()));
            }
            return Optional.of(new ParsedPrice(price, currency));
        }
        return Optional.empty();
    }

    private Optional<ParsedPrice> extractWithRegex(String text) {
        Matcher before = SYMBOL_BEFORE.matcher(text);
        if (before.find()) {
            BigDecimal price = parseDecimal(before.group(2));
            if (price != null) {
                return Optional.of(new ParsedPrice(price, normalizeCurrency(before.group(1))));
            }
        }

        Matcher after = SYMBOL_AFTER.matcher(text);
        if (after.find()) {
            BigDecimal price = parseDecimal(after.group(1));
            if (price != null) {
                return Optional.of(new ParsedPrice(price, normalizeCurrency(after.group(2))));
            }
        }

        return Optional.empty();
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

    private String firstNotBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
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
